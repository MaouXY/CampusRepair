-- 24_seed_workers_scope.sql
-- 第 1 批需求：师傅按「工种 + 责任区」两个维度分类，并新增 2 名师傅
--   1) 原 李师傅(worker01) 负责宿舍区（已在 22 号脚本回填）
--   2) 新增 孙师傅(worker04)：电子器械 / 电教设备，责任区 教学区 + 实验实训区
--   3) 新增 郑师傅(worker05)：公共设施，责任区 公共区域
-- 密码与其它演示账号一致（{noop}123456），仅用于演示环境。
-- 幂等：使用 INSERT ... ON DUPLICATE KEY UPDATE / 先删后插，可重复执行。

USE campus_repair;

INSERT INTO user_account (id, username, password_hash, real_name, phone, role_code, enabled, created_at, updated_at, deleted)
VALUES
    (12007, 'worker04', '{noop}123456', '孙师傅', '13800001207', 'WORKER', 1, NOW(), NOW(), 0),
    (12008, 'worker05', '{noop}123456', '郑师傅', '13800001208', 'WORKER', 1, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name), phone = VALUES(phone),
                        password_hash = VALUES(password_hash), enabled = 1, deleted = 0;

INSERT INTO worker_profile (worker_id, department_name, work_types, duty_areas, skill_tags,
                            max_active_orders, dispatch_enabled, created_at, updated_at, deleted)
VALUES
    (12007, '电子设备组', '["电子器械","电教设备"]', '["教学区","实验实训区"]',
     '["电教设备","电子器械","网络设备"]', 4, 1, NOW(), NOW(), 0),
    (12008, '公共设施组', '["公共设施"]', '["公共区域"]',
     '["公共设施","道路","绿化"]', 4, 1, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE department_name = VALUES(department_name), work_types = VALUES(work_types),
                        duty_areas = VALUES(duty_areas), skill_tags = VALUES(skill_tags),
                        max_active_orders = VALUES(max_active_orders), dispatch_enabled = 1, deleted = 0;

-- 责任区为空的存量师傅：补成"不限区域"之外的空数组语义（NULL 表示不限），这里保持 NULL 不动。
SELECT id, username, real_name, role_code FROM user_account WHERE role_code = 'WORKER' ORDER BY id;
SELECT worker_id, department_name, work_types, duty_areas, skill_tags FROM worker_profile ORDER BY worker_id;
