-- 师傅的「工种 + 责任区」双维度，以及工单列表排序支持
-- 背景：指导师要求师傅分类（宿舍区/公共区域/电子器械），且二级管理员可跨类派单

ALTER TABLE worker_profile
    ADD COLUMN work_types JSON NULL COMMENT '工种类别，如 ["水电","门窗家具","电子器械"]' AFTER department_name,
    ADD COLUMN duty_areas JSON NULL COMMENT '责任区，如 ["宿舍区","教学区"]' AFTER work_types;

-- 存量三位师傅补齐两个维度（按原有部门/技能推断）
UPDATE worker_profile SET
    work_types = JSON_ARRAY('水电', '门窗家具', '公共设施'),
    duty_areas = JSON_ARRAY('宿舍区')
WHERE worker_id = 10002;

UPDATE worker_profile SET
    work_types = JSON_ARRAY('水电', '公共设施'),
    duty_areas = JSON_ARRAY('教学区', '实验实训区')
WHERE worker_id = 12004;

UPDATE worker_profile SET
    work_types = JSON_ARRAY('空调照明', '公共设施'),
    duty_areas = JSON_ARRAY('图书馆', '教学区')
WHERE worker_id = 12005;

-- 兜底：其余师傅给空数组，避免 NULL 判断到处写
UPDATE worker_profile SET work_types = JSON_ARRAY(), duty_areas = JSON_ARRAY()
WHERE work_types IS NULL OR duty_areas IS NULL;
