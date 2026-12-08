package org.jeecg.modules.bems.mqtt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.bems.mqtt.entity.PassDeviceEntity;
import org.jeecg.modules.bems.mqtt.mapper.PassDeviceMapper;
import org.jeecg.modules.bems.mqtt.service.PassDeviceService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class PassDeviceServiceImpl
        extends ServiceImpl<PassDeviceMapper, PassDeviceEntity>
        implements PassDeviceService {

    @Override
    public PassDeviceEntity getBySn(String sn) {
        if (sn == null || sn.trim().isEmpty()) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<PassDeviceEntity>()
                .eq(PassDeviceEntity::getSn, sn.trim())
                .last("limit 1"));
    }

    @Override
    public List<PassDeviceEntity> listVehicleDevices() {
        List<PassDeviceEntity> list = list(new LambdaQueryWrapper<PassDeviceEntity>()
                .eq(PassDeviceEntity::getDeviceKind, "vehicle")
                .eq(PassDeviceEntity::getStatus, 1)
                .orderByAsc(PassDeviceEntity::getId));
        return list == null ? Collections.emptyList() : list;
    }
}
