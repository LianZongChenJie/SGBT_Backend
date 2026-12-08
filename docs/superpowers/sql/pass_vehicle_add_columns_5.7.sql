-- =============================================================
-- 智慧通行（车辆抬杆）—— 增量变更 SQL
-- 目标库：生产 MySQL 5.7.44（bems 库）
-- 基线：mqtt_camera_vehicle_record 现有 36 字段（与生产完全一致）
-- 内容：8 个新增字段 + 3 个索引 + 1 张设备档案表
-- 特性：幂等，字段/索引/表已存在自动跳过，可重复执行
-- 执行：docker exec -i -e MYSQL_PWD='***' mysql-5.7 \
--         mysql -uroot --default-character-set=utf8mb4 bems < 本文件
-- =============================================================

-- -------------------------------------------------------------
-- 一、车辆识别记录表：新增 8 个字段
-- -------------------------------------------------------------

-- 1. 车牌加密状态
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='plate_encryption_state'),
  'SELECT ''skip: plate_encryption_state''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN plate_encryption_state int DEFAULT NULL COMMENT ''车牌加密状态 0未加密 1加密'' AFTER plate_num'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 车牌类型
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='plate_type'),
  'SELECT ''skip: plate_type''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN plate_type int DEFAULT NULL COMMENT ''车牌类型 1普通蓝牌 11新能源小型 12新能源大型 等'' AFTER plate_color'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 3. 通行时间（设备本地时间解析后的 datetime，用于排序统计）
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='pass_time'),
  'SELECT ''skip: pass_time''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN pass_time datetime DEFAULT NULL COMMENT ''设备本地时间解析后的datetime，用于排序与统计'' AFTER local_time'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 4. 平台判定方向（以设备档案为准，不信报文 inout）
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='direction'),
  'SELECT ''skip: direction''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN direction varchar(8) DEFAULT NULL COMMENT ''平台判定方向 in=进场 out=出场，以设备档案为准'' AFTER `inout`'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 5. 开闸标志
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='open_flag'),
  'SELECT ''skip: open_flag''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN open_flag int DEFAULT NULL COMMENT ''开闸标志，0未开闸'' AFTER plate_number'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 6. 关联目标数量
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='ass_obt_num'),
  'SELECT ''skip: ass_obt_num''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN ass_obt_num int DEFAULT NULL COMMENT ''关联目标数量'' AFTER ass_obt_type'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 7. 事件类型
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='ae_type'),
  'SELECT ''skip: ae_type''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN ae_type int DEFAULT NULL COMMENT ''事件类型 0正常过车 1滞留 2折返 3压线'' AFTER ass_obt_num'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 8. MQTT deviceName
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='device_name'),
  'SELECT ''skip: device_name''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN device_name varchar(64) DEFAULT NULL COMMENT ''MQTT deviceName，下发指令用'' AFTER sn'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- -------------------------------------------------------------
-- 二、新增 3 个索引
-- -------------------------------------------------------------
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_pass_time'),
  'SELECT ''skip: idx_pass_time''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_pass_time (pass_time)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_direction'),
  'SELECT ''skip: idx_direction''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_direction (direction)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_device_name'),
  'SELECT ''skip: idx_device_name''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_device_name (device_name)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- -------------------------------------------------------------
-- 三、设备档案表（新表）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `pass_device` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sn` varchar(64) NOT NULL COMMENT '设备SN，如 15ZG291040287682',
  `device_name` varchar(64) DEFAULT NULL COMMENT 'MQTT deviceName，如 041091cbc8bef38d',
  `device_alias` varchar(64) DEFAULT NULL COMMENT '显示名称，如 东门入口相机',
  `location` varchar(128) DEFAULT NULL COMMENT '安装位置，页面停车场列显示',
  `direction` varchar(8) NOT NULL COMMENT '方向 in=进场 out=出场',
  `device_kind` varchar(16) DEFAULT 'vehicle' COMMENT '设备类型 vehicle=车牌相机 face=人脸门禁',
  `status` tinyint(4) DEFAULT '1' COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sn` (`sn`),
  KEY `idx_direction` (`direction`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通行设备档案';

-- -------------------------------------------------------------
-- 四、初始化两台现场设备
--    device_alias / location 为占位值，按现场实际叫法修改
-- -------------------------------------------------------------
INSERT INTO pass_device (sn, device_name, device_alias, location, direction, device_kind, status, create_time, update_time)
VALUES
  ('15ZG291040287682', '041091cbc8bef38d', '入口相机', NULL, 'in',  'vehicle', 1, NOW(), NOW()),
  ('15ZL061551453232', 'c24429c560aba346', '出口相机', NULL, 'out', 'vehicle', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
  device_name = VALUES(device_name),
  update_time = NOW();

-- -------------------------------------------------------------
-- 五、执行后自检
-- -------------------------------------------------------------
SELECT COUNT(*) AS total_columns
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mqtt_camera_vehicle_record';

SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'mqtt_camera_vehicle_record'
  AND COLUMN_NAME IN ('plate_encryption_state','plate_type','pass_time','direction','open_flag','ass_obt_num','ae_type','device_name')
ORDER BY ORDINAL_POSITION;

SELECT sn, device_name, device_alias, location, direction FROM pass_device;
