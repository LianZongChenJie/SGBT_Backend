package org.jeecg.modules.bems.mdm.entity;

import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.bems.entity.BaseEntity;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备属性
 */
@TableName("device_attribute")
@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceAttribute extends BaseEntity {

    /**
     * 读写级别：只读
     */
    public static final String READWRITE_LEVEL_READ = "0";
    /**
     * 读写级别：读写
     */
    public static final String READWRITE_LEVEL_WRITE = "1";

    /**
     * 值类型：布尔
     */
    public static final String VALUE_TYPE_BOOL = "BOOL";
    /**
     * 值类型：数值
     */
    public static final String VALUE_TYPE_DOUBLE = "DOUBLE";

    /**
     * 设备id
     */
    private Long deviceId;

    /**
     * 属性名
     * <p>业务判断依据（功率因数分相、变损点位匹配、碳排口径等均按此字段的关键字识别），
     * 不允许随意修改；页面展示请统一用 {@link #displayName()}。</p>
     */
    private String attributeName;

    /**
     * 显示别名
     * <p>仅用于页面/大屏展示，改名只改这一列，不影响任何按 attribute_name 做的业务判断。</p>
     */
    private String aliasName;

    /**
     * 属性编码
     */
    private String attributeCode;

    /**
     * 单位
     */
    private String unit;

    /**
     * 读写等级 只读：1；读写：0
     */
    private String readwriteLevel;

    /**
     * 排序字段
     */
    private Integer sort;

    /**
     * 采集值
     */
    private String value;

    /**
     * 质量戳
     */
    private String qualityStamp;



    /**
     * 质量戳中文名称(质量码 -> quality_stamp.desc，查询返回用)
     */
    @TableField(exist = false)
    private String qualityStampName;

    /**
     * 质量戳英文名称(质量码 -> quality_stamp.name，查询返回用)
     */
    @TableField(exist = false)
    private String qualityStampEn;

    /**
     * 采集时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime gatherTime;

    /**
     * 采集编码
     */
    private String acquisitionCoding;

    /**
     * 属性值类型
     */
    private String valueType;
    /**
     * 属性值配置
     */
    private String valueConfig;

    /**
     * 展示用名称：优先取别名，别名未配置时回落原始属性名。
     * <p>所有对外的名称展示（列表、报警记录、报警内容、大屏标签）都应走这里，
     * 而业务判断（按名字 contains / eq 识别点位）必须继续用 {@link #getAttributeName()}。</p>
     */
    public String displayName() {
        return StringUtils.isNotBlank(aliasName) ? aliasName : attributeName;
    }

    public static DeviceAttribute convert(DeviceModelAttribute data){
        DeviceAttribute res = new DeviceAttribute();
        res.setAttributeName(data.getAttributeName());
        res.setAttributeCode(data.getAttributeCode());
        res.setUnit(data.getUnit());
        res.setSort(data.getSort());
        res.setReadwriteLevel(data.getReadwriteLevel());
        res.setValueType(data.getValueType());
        res.setValueConfig(data.getValueConfig());
        return res;
    }

    public String convertValue(String value){
        try{
            if(StringUtils.isEmpty(valueConfig)){
                return value;
            }
            List<ValueConfigEntity> valueConfigEntities = JSONArray.parseArray(valueConfig, ValueConfigEntity.class);
            for(ValueConfigEntity entity : valueConfigEntities){
                if(entity.getKey().equals(value)){
                    return entity.getValue();
                }
            }
            return value;
        }catch (Exception e){
            return value;
        }
    }

    /**
     * 设备关联请求参数
     */
    @Data
    public static class ValueConfigEntity {
        private String key;
        private String value;
    }
}
