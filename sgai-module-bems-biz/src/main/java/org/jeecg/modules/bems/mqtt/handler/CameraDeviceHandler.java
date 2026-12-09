package org.jeecg.modules.bems.mqtt.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.bems.mqtt.dto.ImageResultDTO;
import org.jeecg.modules.bems.mqtt.dto.ResultReportDTO;
import org.jeecg.modules.bems.mqtt.entity.CameraMessageLogEntity;
import org.jeecg.modules.bems.mqtt.entity.PassDeviceEntity;
import org.jeecg.modules.bems.mqtt.entity.VehicleRecordEntity;
import org.jeecg.modules.bems.mqtt.service.CameraMessageLogService;
import org.jeecg.modules.bems.mqtt.service.PassDeviceService;
import org.jeecg.modules.bems.mqtt.service.VehicleRecordService;
import org.jeecg.modules.bems.mqtt.vo.HandleResult;
import org.jeecg.modules.bems.mqtt.vo.ResultRspVO;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 车牌相机消息处理器
 * <p>
 * 处理 cmd = result（识别结果）与 image_result（图片单独上传）。
 * 方向以 pass_device 档案为准，不依赖报文里的 inout。
 */
@Slf4j
@Component
public class CameraDeviceHandler implements CmdHandler {

    private final VehicleRecordService vehicleRecordService;
    private final CameraMessageLogService cameraMessageLogService;
    private final PassDeviceService passDeviceService;

    public CameraDeviceHandler(VehicleRecordService vehicleRecordService,
                               CameraMessageLogService cameraMessageLogService,
                               PassDeviceService passDeviceService) {
        this.vehicleRecordService = vehicleRecordService;
        this.cameraMessageLogService = cameraMessageLogService;
        this.passDeviceService = passDeviceService;
    }

    @Override
    public Set<String> supportCmds() {
        return new HashSet<>(Arrays.asList("result", "image_result"));
    }

    @Override
    public HandleResult handle(String topic, String payload,
                               String productKey, String deviceName, JSONObject json) {
        String cmd = json.getString("cmd");
        if ("image_result".equals(cmd)) {
            return handleImageResult(topic, payload, productKey, deviceName, json);
        }
        return handleResult(topic, payload, productKey, deviceName, json);
    }

    private HandleResult handleResult(String topic, String payload,
                                      String productKey, String deviceName, JSONObject json) {
        ResultReportDTO dto;
        try {
            dto = JSON.parseObject(payload, ResultReportDTO.class);
        } catch (Exception e) {
            log.error("ResultReportDTO 解析失败", e);
            saveLog(topic, payload, "", null, "param_error");
            return HandleResult.of(ResultRspVO.fail("", "param_error"), productKey, deviceName, "result");
        }

        String msgId = dto.getMsgId();
        String sn = firstNonBlank(dto.getSn(), deviceName);

        try {
            VehicleRecordEntity entity = VehicleRecordEntity.fromDTO(dto);
            entity.setCmd("result");
            entity.setDeviceType("camera");
            entity.setSn(sn);
            entity.setDeviceName(deviceName);

            // 方向以设备档案为准，档案缺失时回退到报文 inout
            PassDeviceEntity device = passDeviceService.getBySn(sn);
            if (device != null && device.getDirection() != null && !device.getDirection().trim().isEmpty()) {
                entity.setDirection(device.getDirection().trim());
            } else {
                entity.setDirection(dto.getInout());
                log.warn("设备档案缺失或方向未配置，sn={}，方向回退为报文 inout={}", sn, dto.getInout());
            }

            vehicleRecordService.saveOrUpdateByMsgId(entity);
            saveLog(topic, payload, msgId, entity.getId(), "ok");

            log.info("车辆识别落库 id={}, sn={}, plate={}, 方向={}(报文={}), 时间={}",
                    entity.getId(), sn, entity.getPlateNum(),
                    entity.getDirection(), dto.getInout(), entity.getLocalTime());
            return HandleResult.of(ResultRspVO.ok(msgId), productKey, deviceName, "result");
        } catch (Exception e) {
            log.error("处理识别结果失败 msgId={}", msgId, e);
            saveLog(topic, payload, msgId, null, "server_error");
            return HandleResult.of(ResultRspVO.fail(msgId, "server_error"), productKey, deviceName, "result");
        }
    }

    private HandleResult handleImageResult(String topic, String payload,
                                           String productKey, String deviceName, JSONObject json) {
        ImageResultDTO dto;
        try {
            dto = JSON.parseObject(payload, ImageResultDTO.class);
        } catch (Exception e) {
            log.error("ImageResultDTO 解析失败", e);
            saveLog(topic, payload, "", null, "param_error");
            return HandleResult.of(ResultRspVO.fail("", "param_error"), productKey, deviceName, "image_result");
        }

        String msgId = dto.getMsgId();
        try {
            VehicleRecordEntity record = vehicleRecordService.findLatestByUtcTs(dto.getUtcTs());
            if (record == null) {
                log.warn("未找到匹配的 result 记录，utcTs={}", dto.getUtcTs());
                saveLog(topic, payload, msgId, null, "no_match_record");
                return HandleResult.of(ResultRspVO.fail(msgId, "no_match_record"), productKey, deviceName, "image_result");
            }

            record.setCmd("image_result");
            record.setFullPic(dto.getFullPic());
            record.setPlatePic(dto.getPlatePic());
            record.setFullPicLen(dto.getFullPicLen());
            record.setPlatePicLen(dto.getPlatePicLen());
            record.setImageUploaded(true);
            record.setImageMsgId(msgId);
            vehicleRecordService.updateById(record);

            log.info("图片已关联 id={}, plate={}", record.getId(), record.getPlateNum());
            saveLog(topic, payload, msgId, record.getId(), "ok");
            return HandleResult.of(ResultRspVO.ok(msgId), productKey, deviceName, "image_result");
        } catch (Exception e) {
            log.error("处理图片消息失败 msgId={}", msgId, e);
            saveLog(topic, payload, msgId, null, "server_error");
            return HandleResult.of(ResultRspVO.fail(msgId, "server_error"), productKey, deviceName, "image_result");
        }
    }

    private void saveLog(String topic, String payload, String msgId, Long recordId, String status) {
        try {
            CameraMessageLogEntity logEntity = new CameraMessageLogEntity();
            logEntity.setTopic(topic);
            logEntity.setMsgId(msgId);
            logEntity.setPayload(payload);
            logEntity.setRecordId(recordId);
            logEntity.setStatus(status);
            logEntity.setDirection("up");
            cameraMessageLogService.save(logEntity);
        } catch (Exception e) {
            log.error("保存消息日志失败", e);
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return null;
    }
}
