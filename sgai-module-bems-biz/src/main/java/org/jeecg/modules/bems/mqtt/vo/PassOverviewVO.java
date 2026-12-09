package org.jeecg.modules.bems.mqtt.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 智慧通行 - 车辆统计概览
 */
@Data
@ApiModel(value = "智慧通行车辆统计概览")
public class PassOverviewVO {

    @ApiModelProperty(value = "今日进场车辆数（按车牌去重）")
    private Integer todayInCount = 0;

    @ApiModelProperty(value = "今日出场车辆数（按车牌去重）")
    private Integer todayOutCount = 0;

    @ApiModelProperty(value = "当前在场车辆数：今日进场次数大于出场次数的车牌数量")
    private Integer currentInCount = 0;

    @ApiModelProperty(value = "昨日同期进场车辆数")
    private Integer yesterdayInCount = 0;

    @ApiModelProperty(value = "今日进场较昨日同期的变化百分比，正数为增长，无对比数据时为 null")
    private Double todayInChangeRate;

    @ApiModelProperty(value = "今日通行记录总条数")
    private Integer todayRecordCount = 0;
}
