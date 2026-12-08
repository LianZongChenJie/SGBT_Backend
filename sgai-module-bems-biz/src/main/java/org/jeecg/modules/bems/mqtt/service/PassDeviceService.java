package org.jeecg.modules.bems.mqtt.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.bems.mqtt.entity.PassDeviceEntity;

import java.util.List;

public interface PassDeviceService extends IService<PassDeviceEntity> {

    /**
     * 按 sn 查设备档案
     */
    PassDeviceEntity getBySn(String sn);

    /**
     * 查启用中的车辆设备（用于下拉、方向映射）
     */
    List<PassDeviceEntity> listVehicleDevices();
}
