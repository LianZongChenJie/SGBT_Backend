-- =============================================================
-- 智慧通行（车辆抬杆）数据库变更 —— 生产执行版
-- 生成日期：2026-12-08
-- 依据：2026-12-08 现场真实 MQTT 报文
-- 特性：幂等，可重复执行；表/字段/索引已存在会自动跳过
-- 建议：执行前先备份 bems 库
--       mysqldump -h<host> -u<user> -p bems mqtt_camera_vehicle_record > backup_$(date +%F).sql
-- =============================================================

-- -------------------------------------------------------------
-- 1. 车辆识别记录表（表不存在时按完整结构创建）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `mqtt_camera_vehicle_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cmd` varchar(32) DEFAULT NULL COMMENT '命令：result / image_result',
  `msg_id` varchar(32) DEFAULT NULL COMMENT '结果上报消息ID',
  `device_type` varchar(32) DEFAULT NULL COMMENT '设备类型标识',
  `image_msg_id` varchar(32) DEFAULT NULL COMMENT 'image_result 的消息ID',
  `type` varchar(16) DEFAULT NULL COMMENT 'online/offline',
  `plate_num` varchar(32) DEFAULT NULL COMMENT '车牌号',
  `plate_encryption_state` int DEFAULT NULL COMMENT '车牌加密状态 0未加密 1加密',
  `plate_color` varchar(16) DEFAULT NULL COMMENT '车牌底色',
  `plate_type` int DEFAULT NULL COMMENT '车牌类型 0未知1普通蓝牌2普通黑牌3普通黄牌4双层黄牌5警察6武警7双层武警8单层军牌9双层军牌10个性11新能源小型12新能源大型13大使馆14领事馆15民航16应急17香港单牌18香港双牌19澳门单牌20澳门双牌21电字牌',
  `plate_val` tinyint(1) DEFAULT NULL COMMENT '是否真牌',
  `confidence` int DEFAULT NULL COMMENT '置信度',
  `car_logo` varchar(32) DEFAULT NULL COMMENT '车辆品牌',
  `car_color` varchar(16) DEFAULT NULL COMMENT '车辆颜色',
  `vehicle_type` varchar(16) DEFAULT NULL COMMENT '车辆类型',
  `utc_ts` bigint DEFAULT NULL COMMENT 'UTC时间戳',
  `local_time` varchar(32) DEFAULT NULL COMMENT '本地时间',
  `pass_time` datetime DEFAULT NULL COMMENT '设备本地时间解析后的datetime，用于排序与统计',
  `inout` varchar(8) DEFAULT NULL COMMENT 'in/out 设备上报原值',
  `direction` varchar(8) DEFAULT NULL COMMENT '平台判定方向 in=进场 out=出场，以设备档案为准',
  `is_whitelist` tinyint(1) DEFAULT NULL COMMENT '是否白名单',
  `trigger_type` varchar(16) DEFAULT NULL COMMENT '触发方式',
  `ass_obt_type` int DEFAULT NULL COMMENT '关联目标类型',
  `ass_obt_num` int DEFAULT NULL COMMENT '关联目标数量',
  `ae_type` int DEFAULT NULL COMMENT '事件类型 0正常过车1滞留2折返3压线',
  `full_pic_path` varchar(255) DEFAULT NULL COMMENT '全景图路径',
  `plate_pic_path` varchar(255) DEFAULT NULL COMMENT '车牌图路径',
  `full_pic` longtext COMMENT '全景图base64',
  `plate_pic` longtext COMMENT '车牌图base64',
  `full_pic_len` int DEFAULT NULL COMMENT '全景图长度',
  `plate_pic_len` int DEFAULT NULL COMMENT '车牌图长度',
  `image_uploaded` tinyint(1) DEFAULT '0' COMMENT '图片是否已上传',
  `plate_number` int DEFAULT NULL COMMENT '车牌序号',
  `open_flag` int DEFAULT NULL COMMENT '开闸标志，0未开闸',
  `speed` int DEFAULT NULL COMMENT '算法识别速度',
  `per_hour` int DEFAULT NULL COMMENT '雷达测试速度',
  `sn` varchar(64) DEFAULT NULL COMMENT '相机SN',
  `device_name` varchar(64) DEFAULT NULL COMMENT 'MQTT deviceName，下发指令用',
  `parking_space_num` int DEFAULT NULL COMMENT '车位编号',
  `create_by` varchar(255) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建日期',
  `update_by` varchar(255) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新日期',
  `sys_org_code` varchar(255) DEFAULT NULL COMMENT '所属部门',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_msg_id` (`msg_id`),
  KEY `idx_utc_ts` (`utc_ts`),
  KEY `idx_plate_num` (`plate_num`),
  KEY `idx_pass_time` (`pass_time`),
  KEY `idx_direction` (`direction`),
  KEY `idx_device_name` (`device_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车辆识别记录';

-- -------------------------------------------------------------
-- 2. 老表补字段（表已存在时逐列判断，已存在则跳过）
-- -------------------------------------------------------------

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='plate_encryption_state'),
  'SELECT ''plate_encryption_state 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN plate_encryption_state int DEFAULT NULL COMMENT ''车牌加密状态 0未加密 1加密'' AFTER plate_num'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='plate_type'),
  'SELECT ''plate_type 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN plate_type int DEFAULT NULL COMMENT ''车牌类型'' AFTER plate_color'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='pass_time'),
  'SELECT ''pass_time 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN pass_time datetime DEFAULT NULL COMMENT ''设备本地时间解析后的datetime'' AFTER local_time'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='direction'),
  'SELECT ''direction 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN direction varchar(8) DEFAULT NULL COMMENT ''平台判定方向 in=进场 out=出场'' AFTER `inout`'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='open_flag'),
  'SELECT ''open_flag 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN open_flag int DEFAULT NULL COMMENT ''开闸标志，0未开闸'' AFTER plate_number'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='ass_obt_num'),
  'SELECT ''ass_obt_num 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN ass_obt_num int DEFAULT NULL COMMENT ''关联目标数量'' AFTER ass_obt_type'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='ae_type'),
  'SELECT ''ae_type 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN ae_type int DEFAULT NULL COMMENT ''事件类型 0正常过车1滞留2折返3压线'' AFTER ass_obt_num'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND COLUMN_NAME='device_name'),
  'SELECT ''device_name 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD COLUMN device_name varchar(64) DEFAULT NULL COMMENT ''MQTT deviceName'' AFTER sn'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- -------------------------------------------------------------
-- 3. 老表补索引（已存在则跳过）
-- -------------------------------------------------------------
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_pass_time'),
  'SELECT ''idx_pass_time 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_pass_time (pass_time)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_direction'),
  'SELECT ''idx_direction 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_direction (direction)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='mqtt_camera_vehicle_record' AND INDEX_NAME='idx_device_name'),
  'SELECT ''idx_device_name 已存在''',
  'ALTER TABLE mqtt_camera_vehicle_record ADD INDEX idx_device_name (device_name)'));
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- -------------------------------------------------------------
-- 4. 通行设备档案表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `pass_device` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sn` varchar(64) NOT NULL COMMENT '设备SN，如 15ZG291040287682',
  `device_name` varchar(64) DEFAULT NULL COMMENT 'MQTT deviceName，如 041091cbc8bef38d',
  `device_alias` varchar(64) DEFAULT NULL COMMENT '显示名称，如 东门入口相机',
  `location` varchar(128) DEFAULT NULL COMMENT '安装位置，页面停车场列显示',
  `direction` varchar(8) NOT NULL COMMENT '方向 in=进场 out=出场',
  `device_kind` varchar(16) DEFAULT 'vehicle' COMMENT '设备类型 vehicle=车牌相机 face=人脸门禁',
  `status` tinyint DEFAULT 1 COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sn` (`sn`),
  KEY `idx_direction` (`direction`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通行设备档案';

-- -------------------------------------------------------------
-- 5. 现场两台车牌相机（direction 已由 2026-12-08 数据确认：入口先、出口后）
--    device_alias / location 为占位值，请按现场实际叫法修改
-- -------------------------------------------------------------
INSERT INTO pass_device (sn, device_name, device_alias, location, direction, device_kind, status, create_time, update_time)
VALUES
  ('15ZG291040287682', '041091cbc8bef38d', '入口相机', NULL, 'in',  'vehicle', 1, NOW(), NOW()),
  ('15ZL061551453232', 'c24429c560aba346', '出口相机', NULL, 'out', 'vehicle', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
  device_name = VALUES(device_name),
  update_time = NOW();

-- -------------------------------------------------------------
-- 6. 执行后自检（应返回 8 个新字段 + 1 张新表 + 2 条设备）
-- -------------------------------------------------------------
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'mqtt_camera_vehicle_record'
  AND COLUMN_NAME IN ('plate_encryption_state','plate_type','pass_time','direction','open_flag','ass_obt_num','ae_type','device_name')
ORDER BY ORDINAL_POSITION;

SELECT sn, device_name, device_alias, location, direction FROM pass_device;
