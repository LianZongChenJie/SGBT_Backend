package org.jeecg.modules.bems.mqtt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.bems.mqtt.dto.PassVehicleQueryDTO;
import org.jeecg.modules.bems.mqtt.service.PassVehicleQueryService;
import org.jeecg.modules.bems.mqtt.vo.PassOverviewVO;
import org.jeecg.modules.bems.mqtt.vo.PassVehicleRecordVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 智慧通行 - 车辆数据查询接口
 * <p>
 * 数据来源：车牌相机 MQTT 上报（cmd=result），方向以 pass_device 档案为准。
 */
@Slf4j
@Api(tags = "智慧通行-车辆")
@RestController
@RequestMapping("/bems/pass/vehicle")
@AllArgsConstructor
public class PassVehicleController {

    private final PassVehicleQueryService passVehicleQueryService;

    @ApiOperation(value = "统计概览", notes = "今日进场/出场、当前在场、较昨日同期变化")
    @GetMapping("/overview")
    public Result<PassOverviewVO> overview() {
        return Result.ok(passVehicleQueryService.overview());
    }

    @ApiOperation(value = "车辆通行记录分页", notes = "支持车牌模糊、位置、方向、时间范围筛选")
    @GetMapping("/listPage")
    public Result<IPage<PassVehicleRecordVO>> listPage(PassVehicleQueryDTO query) {
        return Result.ok(passVehicleQueryService.listPage(query));
    }

    @ApiOperation(value = "下拉选项", notes = "停车场、车辆类型、方向")
    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.ok(passVehicleQueryService.options());
    }
}
