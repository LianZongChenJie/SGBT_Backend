package org.jeecg.modules.bems.mqtt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * @Description: 通行设备档案（车牌相机 / 人脸门禁）
 * <p>
 * 作用：把 MQTT 报文里的 sn 翻译成 名称、位置、进出方向。
 * 平台统计以本表的 direction 为准，不依赖设备上报的 inout。
 * @Date: 2026-12-08
 */
@Data
@TableName("pass_device")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "pass_device对象", description = "通行设备档案")
public class PassDeviceEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "设备SN，如 15ZG291040287682")
    private String sn;

    @ApiModelProperty(value = "MQTT deviceName，如 041091cbc8bef38d")
    private String deviceName;

    @ApiModelProperty(value = "显示名称，如 东门入口相机")
    private String deviceAlias;

    @ApiModelProperty(value = "安装位置，页面显示用")
    private String location;

    @ApiModelProperty(value = "方向：in=进场，out=出场")
    private String direction;

    @ApiModelProperty(value = "设备类型：vehicle=车牌相机，face=人脸门禁")
    private String deviceKind;

    @ApiModelProperty(value = "状态：1启用 0停用")
    private Integer status;

    private Date createTime;

    private Date updateTime;
}
