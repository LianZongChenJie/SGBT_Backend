package org.jeecg.modules.bems.mqtt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.bems.mqtt.dto.PassVehicleQueryDTO;
import org.jeecg.modules.bems.mqtt.entity.PassDeviceEntity;
import org.jeecg.modules.bems.mqtt.entity.VehicleRecordEntity;
import org.jeecg.modules.bems.mqtt.mapper.VehicleRecordMapper;
import org.jeecg.modules.bems.mqtt.service.PassDeviceService;
import org.jeecg.modules.bems.mqtt.service.PassVehicleQueryService;
import org.jeecg.modules.bems.mqtt.vo.PassOverviewVO;
import org.jeecg.modules.bems.mqtt.vo.PassVehicleRecordVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PassVehicleQueryServiceImpl implements PassVehicleQueryService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 车牌类型编码 -> 名称 */
    private static final Map<Integer, String> PLATE_TYPE_NAMES = new HashMap<>();

    static {
        PLATE_TYPE_NAMES.put(0, "未知");
        PLATE_TYPE_NAMES.put(1, "普通蓝牌");
        PLATE_TYPE_NAMES.put(2, "普通黑牌");
        PLATE_TYPE_NAMES.put(3, "普通黄牌");
        PLATE_TYPE_NAMES.put(4, "双层黄牌");
        PLATE_TYPE_NAMES.put(5, "警察车牌");
        PLATE_TYPE_NAMES.put(6, "武警车牌");
        PLATE_TYPE_NAMES.put(7, "双层武警");
        PLATE_TYPE_NAMES.put(8, "单层军牌");
        PLATE_TYPE_NAMES.put(9, "双层军牌");
        PLATE_TYPE_NAMES.put(10, "个性车牌");
        PLATE_TYPE_NAMES.put(11, "新能源小型车牌");
        PLATE_TYPE_NAMES.put(12, "新能源大型车牌");
        PLATE_TYPE_NAMES.put(13, "大使馆车牌");
        PLATE_TYPE_NAMES.put(14, "领事馆车牌");
        PLATE_TYPE_NAMES.put(15, "民航车牌");
        PLATE_TYPE_NAMES.put(16, "应急车牌");
        PLATE_TYPE_NAMES.put(17, "香港单牌");
        PLATE_TYPE_NAMES.put(18, "香港双牌");
        PLATE_TYPE_NAMES.put(19, "澳门单牌");
        PLATE_TYPE_NAMES.put(20, "澳门双牌");
        PLATE_TYPE_NAMES.put(21, "电字牌");
    }

    private final VehicleRecordMapper vehicleRecordMapper;
    private final PassDeviceService passDeviceService;

    public PassVehicleQueryServiceImpl(VehicleRecordMapper vehicleRecordMapper,
                                       PassDeviceService passDeviceService) {
        this.vehicleRecordMapper = vehicleRecordMapper;
        this.passDeviceService = passDeviceService;
    }

    @Override
    public PassOverviewVO overview() {
        PassOverviewVO vo = new PassOverviewVO();

        LocalDate today = LocalDate.now();
        Date todayStart = startOfDay(today);
        Date tomorrowStart = startOfDay(today.plusDays(1));
        Date now = new Date();

        Integer todayIn = nvl(vehicleRecordMapper.countDistinctPlateByDirection("in", todayStart, tomorrowStart));
        Integer todayOut = nvl(vehicleRecordMapper.countDistinctPlateByDirection("out", todayStart, tomorrowStart));
        Integer todayTotal = nvl(vehicleRecordMapper.countByTimeRange(todayStart, tomorrowStart));
        // 当前在场改为今日口径：今日进场次数 > 出场次数的车牌数
        Integer currentIn = nvl(vehicleRecordMapper.countInSceneBetween(todayStart, tomorrowStart));

        // 昨日同期：昨天 00:00 到 昨天此刻
        LocalDate yesterday = today.minusDays(1);
        Date yesterdayStart = startOfDay(yesterday);
        Date yesterdaySameMoment = new Date(yesterdayStart.getTime() + (now.getTime() - todayStart.getTime()));
        Integer yesterdayIn = nvl(vehicleRecordMapper.countDistinctPlateByDirection("in", yesterdayStart, yesterdaySameMoment));

        vo.setTodayInCount(todayIn);
        vo.setTodayOutCount(todayOut);
        vo.setTodayRecordCount(todayTotal);
        vo.setCurrentInCount(currentIn);
        vo.setYesterdayInCount(yesterdayIn);

        if (yesterdayIn > 0) {
            double rate = (todayIn - yesterdayIn) * 100.0 / yesterdayIn;
            vo.setTodayInChangeRate(Math.round(rate * 10) / 10.0);
        } else if (todayIn > 0) {
            vo.setTodayInChangeRate(100.0);
        } else {
            vo.setTodayInChangeRate(null);
        }
        return vo;
    }

    @Override
    public IPage<PassVehicleRecordVO> listPage(PassVehicleQueryDTO query) {
        int pageNo = query.getPageNo() == null || query.getPageNo() < 1 ? 1 : query.getPageNo();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : query.getPageSize();

        LambdaQueryWrapper<VehicleRecordEntity> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.isNotBlank(query.getPlateNum())) {
            wrapper.like(VehicleRecordEntity::getPlateNum, query.getPlateNum().trim());
        }
        if (StringUtils.isNotBlank(query.getDirection())) {
            wrapper.eq(VehicleRecordEntity::getDirection, query.getDirection().trim());
        }
        if (StringUtils.isNotBlank(query.getSn())) {
            wrapper.eq(VehicleRecordEntity::getSn, query.getSn().trim());
        }
        if (StringUtils.isNotBlank(query.getLocation())) {
            List<String> sns = passDeviceService.list(new LambdaQueryWrapper<PassDeviceEntity>()
                            .eq(PassDeviceEntity::getLocation, query.getLocation().trim()))
                    .stream().map(PassDeviceEntity::getSn).collect(Collectors.toList());
            if (sns.isEmpty()) {
                return new Page<>(pageNo, pageSize);
            }
            wrapper.in(VehicleRecordEntity::getSn, sns);
        }
        if (StringUtils.isNotBlank(query.getStartTime())) {
            wrapper.ge(VehicleRecordEntity::getPassTime, startOfDay(parseDate(query.getStartTime(), LocalDate.now())));
        }
        if (StringUtils.isNotBlank(query.getEndTime())) {
            LocalDate end = parseDate(query.getEndTime(), LocalDate.now());
            wrapper.lt(VehicleRecordEntity::getPassTime, startOfDay(end.plusDays(1)));
        }

        wrapper.isNotNull(VehicleRecordEntity::getPassTime)
                .orderByDesc(VehicleRecordEntity::getPassTime)
                .orderByDesc(VehicleRecordEntity::getId);

        Page<VehicleRecordEntity> page = vehicleRecordMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);

        // 设备档案：sn -> 设备
        Map<String, PassDeviceEntity> deviceMap = passDeviceService.listVehicleDevices().stream()
                .filter(d -> StringUtils.isNotBlank(d.getSn()))
                .collect(Collectors.toMap(PassDeviceEntity::getSn, Function.identity(), (a, b) -> a));

        List<PassVehicleRecordVO> records = new ArrayList<>();
        for (VehicleRecordEntity entity : page.getRecords()) {
            records.add(convert(entity, deviceMap));
        }

        Page<PassVehicleRecordVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public Map<String, Object> options() {
        List<PassDeviceEntity> devices = passDeviceService.listVehicleDevices();

        // 停车场：设备档案 location 去重，未填 location 的不展示
        Set<String> locations = new LinkedHashSet<>();
        for (PassDeviceEntity device : devices) {
            if (StringUtils.isNotBlank(device.getLocation())) {
                locations.add(device.getLocation().trim());
            }
        }
        List<Map<String, String>> parkingLotOptions = new ArrayList<>();
        for (String location : locations) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("parkingLot", location);
            parkingLotOptions.add(item);
        }

        // 车辆类型：协议未提供，按白名单推断
        List<Map<String, String>> parkTypeOptions = new ArrayList<>();
        for (String type : new String[]{"临时车", "包月车"}) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("parkType", type);
            parkTypeOptions.add(item);
        }

        // 方向
        List<Map<String, String>> directionOptions = new ArrayList<>();
        Map<String, String> in = new LinkedHashMap<>();
        in.put("label", "进场");
        in.put("value", "in");
        directionOptions.add(in);
        Map<String, String> out = new LinkedHashMap<>();
        out.put("label", "出场");
        out.put("value", "out");
        directionOptions.add(out);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("parkingLotOptions", parkingLotOptions);
        result.put("parkTypeOptions", parkTypeOptions);
        result.put("directionOptions", directionOptions);
        return result;
    }

    private PassVehicleRecordVO convert(VehicleRecordEntity entity, Map<String, PassDeviceEntity> deviceMap) {
        PassVehicleRecordVO vo = new PassVehicleRecordVO();
        vo.setId(entity.getId());
        vo.setPlateNum(entity.getPlateNum());
        vo.setPlateColor(entity.getPlateColor());
        vo.setPlateType(entity.getPlateType());
        vo.setPlateTypeName(entity.getPlateType() == null ? null : PLATE_TYPE_NAMES.get(entity.getPlateType()));
        vo.setVehicleType(entity.getVehicleType());
        vo.setCarColor(entity.getCarColor());
        vo.setCarLogo(entity.getCarLogo());
        vo.setConfidence(entity.getConfidence());
        vo.setDirection(entity.getDirection());
        vo.setDirectionName(directionName(entity.getDirection()));
        vo.setInout(entity.getInout());
        vo.setLocalTime(entity.getLocalTime());
        vo.setDeviceSn(entity.getSn());
        vo.setDeviceName(entity.getDeviceName());
        vo.setIsWhitelist(entity.getIsWhitelist());
        vo.setTriggerType(entity.getTriggerType());
        vo.setOpenFlag(entity.getOpenFlag());
        vo.setPlateNumber(entity.getPlateNumber());
        vo.setCreateTime(entity.getCreateTime());

        // 车辆类型：协议未提供，按白名单推断
        if (entity.getIsWhitelist() != null) {
            vo.setParkType(entity.getIsWhitelist() ? "包月车" : "临时车");
        }

        Date passTime = entity.getPassTime();
        if (passTime != null) {
            vo.setPassTime(passTime);
            java.time.LocalDateTime ldt = java.time.LocalDateTime.ofInstant(passTime.toInstant(), ZoneId.systemDefault());
            vo.setParkDate(ldt.format(DATE_FMT));
            vo.setParkTime(ldt.format(TIME_FMT));
        }

        PassDeviceEntity device = entity.getSn() == null ? null : deviceMap.get(entity.getSn());
        if (device != null) {
            vo.setDeviceAlias(device.getDeviceAlias());
            vo.setLocation(device.getLocation());
            vo.setParkingLot(device.getLocation());
        }

        // 停车时长：仅出场记录计算，取同车牌最近一次进场
        if ("out".equals(entity.getDirection())
                && passTime != null
                && StringUtils.isNotBlank(entity.getPlateNum())
                && !"null".equalsIgnoreCase(entity.getPlateNum())) {
            Date lastIn = vehicleRecordMapper.findLastInTime(entity.getPlateNum(), passTime);
            if (lastIn != null) {
                long minutes = (passTime.getTime() - lastIn.getTime()) / 60000L;
                if (minutes >= 0) {
                    vo.setParkDurationMinutes((int) minutes);
                    vo.setParkDuration(formatDuration(minutes));
                }
            }
        }
        return vo;
    }

    private String directionName(String direction) {
        if ("in".equals(direction)) {
            return "进场";
        }
        if ("out".equals(direction)) {
            return "出场";
        }
        return direction;
    }

    private String formatDuration(long minutes) {
        if (minutes < 60) {
            return minutes + "分";
        }
        long hours = minutes / 60;
        long rest = minutes % 60;
        return rest == 0 ? hours + "小时" : hours + "小时" + rest + "分";
    }

    private Date startOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private LocalDate parseDate(String text, LocalDate defaultValue) {
        try {
            return LocalDate.parse(text.trim().substring(0, 10));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
