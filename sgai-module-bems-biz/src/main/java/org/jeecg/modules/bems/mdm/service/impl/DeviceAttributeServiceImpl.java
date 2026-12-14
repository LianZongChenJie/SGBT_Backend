package org.jeecg.modules.bems.mdm.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.bems.mdm.dto.AttributeBindingDto;
import org.jeecg.modules.bems.mdm.dto.AttributeData;
import org.jeecg.modules.bems.mdm.dto.DeviceAttributeData;
import org.jeecg.modules.bems.mdm.entity.Device;
import org.jeecg.modules.bems.mdm.entity.DeviceAttribute;
import org.jeecg.modules.bems.mdm.mapper.DeviceAttributeMapper;
import org.jeecg.modules.bems.mdm.service.IDeviceAttributeHistoryService;
import org.jeecg.modules.bems.mdm.service.IDeviceAttributeService;
import org.jeecg.modules.bems.mdm.service.IDeviceService;
import org.jeecg.modules.bems.mdm.vo.DeviceAttributeDataVo;
import org.jeecg.modules.bems.mq.send.MqSendService;
import org.jeecg.modules.bems.patterned.entity.QualityStamp;
import org.jeecg.modules.bems.patterned.service.IQualityStampService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeviceAttributeServiceImpl extends ServiceImpl<DeviceAttributeMapper, DeviceAttribute> implements IDeviceAttributeService {

    private final MqSendService mqSendService;

    private final IDeviceService deviceService;

    private final IDeviceAttributeHistoryService deviceAttributeHistoryService;

    private final IQualityStampService qualityStampService;

    private static final String RUN_STATE = "def_comm_state";

    public DeviceAttributeServiceImpl(MqSendService mqSendService, @Lazy IDeviceService deviceService, IDeviceAttributeHistoryService deviceAttributeHistoryService, IQualityStampService qualityStampService) {
        this.mqSendService = mqSendService;
        this.deviceService = deviceService;
        this.deviceAttributeHistoryService = deviceAttributeHistoryService;
        this.qualityStampService = qualityStampService;
    }

    @Override
    public boolean save(DeviceAttribute entity){
        // 校验名称是否重复
        if(count(new LambdaQueryWrapper<DeviceAttribute>().eq(DeviceAttribute::getDeviceId, entity.getDeviceId()).eq(DeviceAttribute::getAttributeName, entity.getAttributeName())) > 0){
            throw new RuntimeException("已存在相同名称的属性");
        }
        // 别名未指定时默认与属性名一致，保证页面展示不为空
        if (StringUtils.isBlank(entity.getAliasName())) {
            entity.setAliasName(entity.getAttributeName());
        }
        return super.save(entity);
    }

    @Override
    public boolean updateById(DeviceAttribute entity){
        // 入参不带 deviceId，原实现先 setDeviceId(null) 再拿它做 eq 条件，
        // SQL 退化成 device_id = NULL 恒不成立，重名校验实际从未生效。这里先按 id 反查真实 deviceId。
        Long deviceId = entity.getDeviceId();
        if (deviceId == null && entity.getId() != null) {
            DeviceAttribute exist = getById(entity.getId());
            deviceId = exist == null ? null : exist.getDeviceId();
        }
        // 禁止通过编辑修改挂载设备
        entity.setDeviceId(null);
        // 校验名称是否重复
        if (entity.getId() != null
                && StringUtils.isNotBlank(entity.getAttributeName())
                && deviceId != null
                && count(new LambdaQueryWrapper<DeviceAttribute>()
                        .eq(DeviceAttribute::getDeviceId, deviceId)
                        .eq(DeviceAttribute::getAttributeName, entity.getAttributeName())
                        .ne(DeviceAttribute::getId, entity.getId())) > 0) {
            throw new RuntimeException("已存在相同名称的属性");
        }
        return super.updateById(entity);
    }

    /**
     * 只更新显示别名，不触碰 attribute_name，避免影响按属性名做的业务判断。
     * 别名留空时回落为原始属性名。
     */
    @Override
    public boolean updateAlias(Long id, String aliasName) {
        if (id == null) {
            throw new RuntimeException("属性id不能为空");
        }
        DeviceAttribute exist = getById(id);
        if (exist == null) {
            throw new RuntimeException("设备属性不存在");
        }
        String alias = StringUtils.isBlank(aliasName) ? exist.getAttributeName() : aliasName.trim();
        if (alias != null && alias.length() > 255) {
            throw new RuntimeException("别名长度不能超过255个字符");
        }
        DeviceAttribute update = new DeviceAttribute();
        update.setId(id);
        update.setAliasName(alias);
        // 走 super，避免触发上面按 attributeName 的重名校验
        return super.updateById(update);
    }

    @Override
    public IPage<DeviceAttribute> queryPage(DeviceAttribute params) {
        IPage<DeviceAttribute> page = new Page<>(params.getPageNo(),params.getPageSize());
        page = page(page,new LambdaQueryWrapper<DeviceAttribute>()
                .eq(DeviceAttribute::getDeviceId, params.getDeviceId())
                // 页面展示的是别名，搜索要同时命中属性名和别名
                .and(StringUtils.isNotEmpty(params.getAttributeName()), w -> w
                        .like(DeviceAttribute::getAttributeName, params.getAttributeName())
                        .or().like(DeviceAttribute::getAliasName, params.getAttributeName()))
                .like(StringUtils.isNotEmpty(params.getAttributeCode()), DeviceAttribute::getAttributeCode, params.getAttributeCode())
                .orderByDesc(DeviceAttribute::getSort));
        List<DeviceAttribute> records = page.getRecords();
        if (records != null && !records.isEmpty()) {
            // 采集时间取自所属设备(device.last_gather_time)，而非属性表自身 gather_time
            Map<Long, Device> deviceMap = new HashMap<>();
            List<Long> deviceIds = records.stream()
                    .map(DeviceAttribute::getDeviceId)
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (!deviceIds.isEmpty()) {
                List<Device> devices = deviceService.listByIds(deviceIds);
                if (devices != null) {
                    for (Device d : devices) {
                        deviceMap.put(d.getId(), d);
                    }
                }
            }
            // 质量戳字典：ID(码) -> QualityStamp
            Map<String, QualityStamp> qsMap = new HashMap<>();
            List<QualityStamp> qsList = qualityStampService.getList();
            if (qsList != null) {
                for (QualityStamp qs : qsList) {
                    qsMap.put(qs.getID(), qs);
                }
            }
            for (DeviceAttribute attr : records) {
                // 用设备采集时间覆盖属性采集时间（不冗余属性自身时间）
                if (attr.getDeviceId() != null) {
                    Device dev = deviceMap.get(attr.getDeviceId());
                    if (dev != null && dev.getLastGatherTime() != null) {
                        attr.setGatherTime(dev.getLastGatherTime());
                    }
                }
                // BOOL 类型 value 归一化：采集存 1/0，返回统一转为 true/false
                if (DeviceAttribute.VALUE_TYPE_BOOL.equals(attr.getValueType())
                        && attr.getValue() != null) {
                    attr.setValue("1".equals(attr.getValue().trim()) ? "true" : "false");
                }
                // 质量戳中英文翻译：quality_stamp 的 desc/name
//                if (StringUtils.isNotBlank(attr.getQualityStamp())) {
//                    QualityStamp qs = qsMap.get(attr.getQualityStamp().trim());
//                    if (qs != null) {
//                        attr.setQualityStampName(qs.getDesc());
//                        attr.setQualityStampEn(qs.getName());
//                    }
//                }
            }
        }
        return page;
    }

    @Override
    public List<DeviceAttributeDataVo> listByDeviceId(Long deviceId) {
        if(deviceId == null){
            return Collections.emptyList();
        }
        List<DeviceAttribute> list = list(new LambdaQueryWrapper<DeviceAttribute>().eq(DeviceAttribute::getDeviceId, deviceId).orderByAsc(DeviceAttribute::getSort));
        return list.stream().map(item -> DeviceAttributeDataVo.build(deviceId, item.getId(), item.displayName(), item.getAttributeCode(), item.getValue())).collect(Collectors.toList());
    }

    @Override
    public List<DeviceAttribute> getByDeviceId(Long deviceId) {
        return list(new LambdaQueryWrapper<DeviceAttribute>().eq(DeviceAttribute::getDeviceId, deviceId).orderByAsc(DeviceAttribute::getSort));
    }

    @Override
    public String getValueById(Long id) {
        DeviceAttribute entity = getById(id);
        return entity == null ? null : entity.getValue();
    }

    @Override
    @Transactional
    public void updateAttributeValue(Long deviceId,DeviceAttributeData data) {
        // 获取设备采集点位信息
        List<DeviceAttribute> byDeviceId = getByDeviceId(deviceId);
        if(byDeviceId.isEmpty()){
            return;
        }
        Map<String, DeviceAttribute> collect = byDeviceId.stream().collect(Collectors.toMap(DeviceAttribute::getAttributeCode, Function.identity()));
        List<DeviceAttribute> updateList = new ArrayList<>();
        for(AttributeData item : data.getData()){
            // 判断是否变更
            DeviceAttribute deviceAttribute = collect.get(item.getUniqueKey());
            if(deviceAttribute == null){
                continue;
            }
            deviceAttribute.setValue(item.getValue());
            deviceAttribute.setGatherTime(data.getTimestamp());
            updateList.add(deviceAttribute);
            update(new LambdaUpdateWrapper<DeviceAttribute>()
                    .eq(DeviceAttribute::getDeviceId, deviceId)
                    .eq(DeviceAttribute::getAttributeCode,item.getUniqueKey())
                    .set(DeviceAttribute::getValue, item.getValue())
                    .set(DeviceAttribute::getGatherTime, data.getTimestamp())
            );
        }
        // TODO 点位值变化，发送消息
        // 保存历史
        deviceAttributeHistoryService.saveAttributeHistory(updateList);
        try{
            for(DeviceAttribute item : updateList){
                mqSendService.sendDeviceAttributeValueChange(item.getDeviceId(),item.getId(),item.getValue());
            }
        }catch (Exception e){
            log.error("点位值变化消息发送失败",e);
        }
    }

    @Override
    public List<DeviceAttribute> findByDeviceIds(Collection<Long> deviceIds) {
        if(CollectionUtil.isEmpty(deviceIds)){
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<DeviceAttribute>().in(DeviceAttribute::getDeviceId, deviceIds));
    }

    @Override
    public List<DeviceAttribute> findByIds(Collection<Long> ids) {
        if(CollectionUtil.isEmpty(ids)){
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<DeviceAttribute>().in(DeviceAttribute::getId, ids));
    }

    @Override
    public List<DeviceAttribute> findByAttributeCodes(Collection<String> attributeCodes) {
        if (CollectionUtil.isEmpty(attributeCodes)){
            return Collections.emptyList();
        }
        return super.list(new LambdaQueryWrapper<DeviceAttribute>()
                .in(DeviceAttribute::getAttributeCode, attributeCodes));
    }

    /**
     * 设备属性绑定楼控点位
     */
    @Override
    public void bindingBuildingControlPoint(AttributeBindingDto data) {
        String key = getBuildingControlPointKey(data.getGatewayAdr(), data.getBacnetAdr());
        // 更新
        update(new LambdaUpdateWrapper<DeviceAttribute>().eq(DeviceAttribute::getId,data.getPointId()).set(DeviceAttribute::getAcquisitionCoding,key));
    }

    /**
     * 设备属性关联楼控点位数据更新
     *
     * @param gatewayAdr     网关地址
     * @param bacnetAdr      BACnet地址
     * @param value          采集值
     * @param collectionTime 采集时间
     */
    @Override
    public void updateAttributeValue(String gatewayAdr, String bacnetAdr, String value, LocalDateTime collectionTime) {
        String key = getBuildingControlPointKey(gatewayAdr, bacnetAdr);
        updateAttributeValue(key,value,collectionTime);
    }

    /**
     * 设备属性关联楼控点位数据更新
     *
     * @param acquisitionCoding 关联点位
     * @param value             值
     * @param time              采集时间
     */
    @Override
    public void updateAttributeValue(String acquisitionCoding, String value, LocalDateTime time) {
        update(new LambdaUpdateWrapper<DeviceAttribute>()
                .eq(DeviceAttribute::getAcquisitionCoding,acquisitionCoding)
                .set(DeviceAttribute::getValue, value)
                .set(DeviceAttribute::getGatherTime, time)
        );
        // 获取点位关联设备属性
        List<DeviceAttribute> list = list(new LambdaQueryWrapper<DeviceAttribute>().eq(DeviceAttribute::getAcquisitionCoding, acquisitionCoding));
        if(CollectionUtil.isEmpty(list)){
            return;
        }
        Set<Long> deviceIds = list.stream().map(DeviceAttribute::getDeviceId).collect(Collectors.toSet());
        Map<Long,Device> deviceMap = deviceService.findByDeviceIds(deviceIds)
                .stream()
                .collect(Collectors.toMap(Device::getId, Function.identity(),(k1,k2) -> k2));

        for(DeviceAttribute item : list){
            Device device = deviceMap.get(item.getDeviceId());
            if(device == null){
                continue;
            }
            // 设备点位值变更
            mqSendService.sendDeviceAttributeValueChange(item.getDeviceId(),item.getId(),value);
            mqSendService.sendDeviceLastGatherTime(device.getDeviceCode(),time,time.plusMinutes(20));
        }
    }

    @Override
    public void updateAttributeForRunState(String deviceCode, String runState) {
        // 获取设备信息
        Device device = deviceService.getByDeviceCode(deviceCode);
        if(device == null){
            return;
        }
        DeviceAttributeData data = new DeviceAttributeData();
        data.setTimestamp(LocalDateTime.now());
        data.setEquipmentCode(deviceCode);
        AttributeData attributeData = new AttributeData();
        attributeData.setUniqueKey(RUN_STATE);
        attributeData.setValue("在线".equals(runState) ? "1" : "0");
        data.setData(Collections.singletonList(attributeData));
        this.updateAttributeValue(device.getId(),data);
    }

    /**
     * 增加运行状态属性
     *
     * @param deviceId 设备id
     */
    @Override
    public void addRunStateAttribute(Long deviceId) {
        DeviceAttribute attribute = new DeviceAttribute();
        attribute.setDeviceId(deviceId);
        attribute.setAttributeName("通讯状态");
        attribute.setAttributeCode(RUN_STATE);
        attribute.setReadwriteLevel("0");
        attribute.setSort(1);
        save(attribute);
    }

    @Override
    public List<DeviceAttribute> findByDeviceIdsAndCode(Collection<Long> deviceIds, String code) {
        if(CollectionUtil.isEmpty(deviceIds) || StringUtils.isBlank(code)){
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<DeviceAttribute>()
                .eq(DeviceAttribute::getAttributeCode,code)
                .in(DeviceAttribute::getDeviceId,deviceIds));
    }

    private String getBuildingControlPointKey(String gatewayAdr,String bacnetAdr){
        return gatewayAdr + "-" + bacnetAdr;
    }
}
