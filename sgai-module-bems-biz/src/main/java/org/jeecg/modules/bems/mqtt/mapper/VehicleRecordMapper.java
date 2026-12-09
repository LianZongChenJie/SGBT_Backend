package org.jeecg.modules.bems.mqtt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.bems.mqtt.entity.VehicleRecordEntity;

import java.util.Date;

public interface VehicleRecordMapper extends BaseMapper<VehicleRecordEntity> {

    /**
     * 统计时间段内某方向的车辆数（按车牌去重，排除无牌车）
     */
    @Select("SELECT COUNT(DISTINCT plate_num) FROM mqtt_camera_vehicle_record " +
            "WHERE direction = #{direction} " +
            "  AND pass_time >= #{start} AND pass_time < #{end} " +
            "  AND plate_num IS NOT NULL AND plate_num <> 'null' AND plate_num <> ''")
    Integer countDistinctPlateByDirection(@Param("direction") String direction,
                                          @Param("start") Date start,
                                          @Param("end") Date end);

    /**
     * 统计时间段内通行记录总条数
     */
    @Select("SELECT COUNT(*) FROM mqtt_camera_vehicle_record " +
            "WHERE pass_time >= #{start} AND pass_time < #{end}")
    Integer countByTimeRange(@Param("start") Date start, @Param("end") Date end);

    /**
     * 当前在场车辆数：每辆车取最后一条记录，若为进场则算在场（历史累计口径）
     */
    @Select("SELECT COUNT(DISTINCT t.plate_num) FROM (" +
            "  SELECT plate_num, MAX(pass_time) AS last_time " +
            "  FROM mqtt_camera_vehicle_record " +
            "  WHERE plate_num IS NOT NULL AND plate_num <> 'null' AND plate_num <> '' " +
            "    AND pass_time IS NOT NULL " +
            "  GROUP BY plate_num" +
            ") t " +
            "JOIN mqtt_camera_vehicle_record r " +
            "  ON r.plate_num = t.plate_num AND r.pass_time = t.last_time " +
            "WHERE r.direction = 'in'")
    Integer countCurrentIn();

    /**
     * 今日在场车辆数：时间范围内，进场次数大于出场次数的车牌数。
     * <p>
     * 与 countCurrentIn 的区别：只看指定时间窗内的进出，昨天的进场不计入。
     * 处理同一辆车多次进出的情况（进场次数 &gt; 出场次数 才算在场）。
     */
    @Select("SELECT COUNT(*) FROM (" +
            "  SELECT plate_num FROM mqtt_camera_vehicle_record " +
            "  WHERE pass_time >= #{start} AND pass_time < #{end} " +
            "    AND plate_num IS NOT NULL AND plate_num <> 'null' AND plate_num <> '' " +
            "  GROUP BY plate_num " +
            "  HAVING SUM(CASE WHEN direction = 'in' THEN 1 ELSE 0 END) " +
            "       > SUM(CASE WHEN direction = 'out' THEN 1 ELSE 0 END)" +
            ") t")
    Integer countInSceneBetween(@Param("start") Date start, @Param("end") Date end);

    /**
     * 查同一车牌在指定时间之前最近一次进场时间，用于计算停车时长
     */
    @Select("SELECT MAX(pass_time) FROM mqtt_camera_vehicle_record " +
            "WHERE plate_num = #{plateNum} AND direction = 'in' AND pass_time < #{beforeTime}")
    Date findLastInTime(@Param("plateNum") String plateNum,
                        @Param("beforeTime") Date beforeTime);
}
