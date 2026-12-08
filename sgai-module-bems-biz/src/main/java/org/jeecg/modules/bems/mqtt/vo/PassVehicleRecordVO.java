package org.jeecg.modules.bems.mqtt.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 车辆通行记录（列表返回结构）
 * <p>
 * 字段命名对齐前端智慧通行页面的表格列，前端可直接赋值。
 */
@Data
@ApiModel(value = "车辆通行记录")
public class PassVehicleRecordVO {

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "车牌号")
    private String plateNum;

    @ApiModelProperty(value = "车牌底色：蓝色/黄色/绿色等")
    private String plateColor;

    @ApiModelProperty(value = "车牌类型编码")
    private Integer plateType;

    @ApiModelProperty(value = "车牌类型名称，如 普通蓝牌、新能源小型车牌")
    private String plateTypeName;

    @ApiModelProperty(value = "车辆类型，设备上报原值，如 小汽车")
    private String vehicleType;

    @ApiModelProperty(value = "车辆颜色")
    private String carColor;

    @ApiModelProperty(value = "车辆品牌，设备上报原值，如 奥迪-A3")
    private String carLogo;

    @ApiModelProperty(value = "置信度 0-28")
    private Integer confidence;

    @ApiModelProperty(value = "方向 in=进场 out=出场，以设备档案为准")
    private String direction;

    @ApiModelProperty(value = "方向名称：进场 / 出场")
    private String directionName;

    @ApiModelProperty(value = "设备上报的原始 inout 值，用于对账")
    private String inout;

    @ApiModelProperty(value = "通行时间 yyyy-MM-dd HH:mm:ss，取自设备本地时间")
    private Date passTime;

    @ApiModelProperty(value = "日期 yyyy-MM-dd，页面日期列")
    private String parkDate;

    @ApiModelProperty(value = "时间 HH:mm:ss，页面时间列")
    private String parkTime;

    @ApiModelProperty(value = "设备原始本地时间字符串，如 2026/12/08 14:46:50")
    private String localTime;

    @ApiModelProperty(value = "设备SN")
    private String deviceSn;

    @ApiModelProperty(value = "MQTT deviceName")
    private String deviceName;

    @ApiModelProperty(value = "设备名称，取自设备档案")
    private String deviceAlias;

    @ApiModelProperty(value = "安装位置，取自设备档案")
    private String location;

    @ApiModelProperty(value = "停车场，等同 location，方便前端直接赋值")
    private String parkingLot;

    @ApiModelProperty(value = "车辆类型：包月车/临时车，由 is_whitelist 推断，非设备上报")
    private String parkType;

    @ApiModelProperty(value = "车位号，设备协议未提供，恒为 null")
    private String spaceNo;

    @ApiModelProperty(value = "停车时长（分钟），仅出场记录有值")
    private Integer parkDurationMinutes;

    @ApiModelProperty(value = "停车时长文本，如 1小时35分，仅出场记录有值")
    private String parkDuration;

    @ApiModelProperty(value = "是否白名单")
    private Boolean isWhitelist;

    @ApiModelProperty(value = "触发方式：video/hwtrigger/swtrigger")
    private String triggerType;

    @ApiModelProperty(value = "开闸标志，0=未开闸")
    private Integer openFlag;

    @ApiModelProperty(value = "车牌序号，相机累计计数")
    private Integer plateNumber;

    @ApiModelProperty(value = "入库时间，服务器时间")
    private Date createTime;
}
