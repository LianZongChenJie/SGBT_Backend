package org.jeecg.modules.bems.mqtt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.jeecg.modules.bems.mqtt.dto.PassVehicleQueryDTO;
import org.jeecg.modules.bems.mqtt.vo.PassOverviewVO;
import org.jeecg.modules.bems.mqtt.vo.PassVehicleRecordVO;

import java.util.Map;

/**
 * 智慧通行 - 车辆数据查询
 */
public interface PassVehicleQueryService {

    /**
     * 统计概览：今日进场、今日出场、当前在场、较昨日变化
     */
    PassOverviewVO overview();

    /**
     * 车辆通行记录分页
     */
    IPage<PassVehicleRecordVO> listPage(PassVehicleQueryDTO query);

    /**
     * 前端下拉选项：停车场、车辆类型
     */
    Map<String, Object> options();
}
