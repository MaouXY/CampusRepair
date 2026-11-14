-- 派单快照增加「工种 / 责任区 / 责任区得分」，与 worker_profile 的双维度对齐
ALTER TABLE worker_dispatch_score_snapshot
    ADD COLUMN work_types JSON NULL COMMENT '工种类别快照' AFTER department_name,
    ADD COLUMN duty_areas JSON NULL COMMENT '责任区快照' AFTER work_types,
    ADD COLUMN duty_area_score DECIMAL(6, 2) NULL COMMENT '责任区匹配得分' AFTER department_score;
