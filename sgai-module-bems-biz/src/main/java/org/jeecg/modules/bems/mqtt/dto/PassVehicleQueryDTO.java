package org.jeecg.modules.bems.mqtt.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 车辆通行记录查询参数
 */
@Data
@ApiModel(value = "车辆通行记录查询参数")
public class PassVehicleQueryDTO {

    @ApiModelProperty(value = "页码，从1开始", example = "1")
    private Integer pageNo = 1;

    @ApiModelProperty(value = "每页条数", example = "10")
    private Integer pageSize = 10;

    @ApiModelProperty(value = "车牌号，模糊匹配")
    private String plateNum;

    @ApiModelProperty(value = "位置/停车场，精确匹配设备档案 location")
    private String location;

    @ApiModelProperty(value = "方向：in=进场 out=出场")
    private String direction;

    @ApiModelProperty(value = "设备SN")
    private String sn;

    @ApiModelProperty(value = "开始日期 yyyy-MM-dd，按设备通行时间过滤")
    private String startTime;

    @ApiModelProperty(value = "结束日期 yyyy-MM-dd，含当天")
    private String endTime;
}
