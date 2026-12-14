package org.jeecg.modules.bems.mdm.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.bems.mdm.dto.AttributeBindingDto;
import org.jeecg.modules.bems.mdm.dto.DeviceAttributeData;
import org.jeecg.modules.bems.mdm.entity.DeviceAttribute;
import org.jeecg.modules.bems.mdm.vo.DeviceAttributeDataVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface IDeviceAttributeService extends IService<DeviceAttribute> {

    IPage<DeviceAttribute> queryPage(DeviceAttribute params);

    /**
     * 只更新显示别名（alias_name），不改 attribute_name。
     * 别名留空时回落为原始属性名。
     *
     * @param id        属性id
     * @param aliasName 新别名
     * @return 是否成功
     */
    boolean updateAlias(Long id, String aliasName);

    List<DeviceAttributeDataVo> listByDeviceId(Long deviceId);

    List<DeviceAttribute> getByDeviceId(Long deviceId);

    String getValueById(Long id);

    void updateAttributeValue(Long deviceId,DeviceAttributeData data);

    List<DeviceAttribute> findByDeviceIds(Collection<Long> deviceIds);

    List<DeviceAttribute> findByIds(Collection<Long> ids);

    List<DeviceAttribute> findByAttributeCodes(Collection<String> deviceCodes);

    /**
     * 设备属性绑定楼控点位
     */
    void bindingBuildingControlPoint(AttributeBindingDto data);

    /**
     * 设备属性关联楼控点位数据更新
     * @param gatewayAdr 网关地址
     * @param bacnetAdr BACnet地址
     * @param value 采集值
     * @param collectionTime 采集时间
     */
    void updateAttributeValue(String gatewayAdr,String bacnetAdr,String value,LocalDateTime collectionTime);

    /**
     * 设备属性关联楼控点位数据更新
     * @param acquisitionCoding 关联点位
     * @param value 值
     * @param time 采集时间
     */
    void updateAttributeValue(String acquisitionCoding,String value,LocalDateTime time);

    /**
     * 设备运行状态更新
     * @param deviceCode 设备编号
     * @param runState 在线，离线
     */
    void updateAttributeForRunState(String deviceCode,String runState);

    /**
     * 增加运行状态属性
     * @param deviceId 设备id
     */
    void addRunStateAttribute(Long deviceId);

    List<DeviceAttribute> findByDeviceIdsAndCode(Collection<Long> deviceIds,String code);
}
