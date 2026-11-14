-- ============================================================
-- 28 宿舍楼与地点细化（指导师需求：要有宿舍楼）
-- 依赖：无
-- 幂等：INSERT ... ON DUPLICATE KEY UPDATE
-- ============================================================
USE campus_repair;

-- 三个宿舍区（根节点），原有「学生宿舍A区」保持原 id 只改名
INSERT INTO repair_location (id, parent_id, name, sort_order, enabled, deleted)
VALUES (30004, NULL, '学生宿舍A区', 20, 1, 0),
       (32001, NULL, '学生宿舍B区', 21, 1, 0),
       (32002, NULL, '学生宿舍C区', 22, 1, 0)
ON DUPLICATE KEY UPDATE name = VALUES(name),
                        sort_order = VALUES(sort_order),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);

-- A 区 1~4 栋（保留 30005=2栋、120303=4栋洗衣房，补 1栋/3栋）
INSERT INTO repair_location (id, parent_id, name, sort_order, enabled, deleted)
VALUES (32011, 30004, '学生宿舍A区-1栋', 11, 1, 0),
       (30005, 30004, '学生宿舍A区-2栋', 12, 1, 0),
       (32013, 30004, '学生宿舍A区-3栋', 13, 1, 0),
       (120303, 30004, '学生宿舍A区-4栋洗衣房', 14, 1, 0)
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id),
                        name = VALUES(name),
                        sort_order = VALUES(sort_order),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);

-- B 区 1~3 栋
INSERT INTO repair_location (id, parent_id, name, sort_order, enabled, deleted)
VALUES (32021, 32001, '学生宿舍B区-1栋', 11, 1, 0),
       (32022, 32001, '学生宿舍B区-2栋', 12, 1, 0),
       (32023, 32001, '学生宿舍B区-3栋', 13, 1, 0)
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id),
                        name = VALUES(name),
                        sort_order = VALUES(sort_order),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);

-- C 区 1~2 栋
INSERT INTO repair_location (id, parent_id, name, sort_order, enabled, deleted)
VALUES (32031, 32002, '学生宿舍C区-1栋', 11, 1, 0),
       (32032, 32002, '学生宿舍C区-2栋', 12, 1, 0)
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id),
                        name = VALUES(name),
                        sort_order = VALUES(sort_order),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);

-- 公共区域（原 5 个分类里「公共设施」类工单需要有落点）
INSERT INTO repair_location (id, parent_id, name, sort_order, enabled, deleted)
VALUES (33001, NULL, '校园公共区域', 50, 1, 0),
       (33002, 33001, '校园公共区域-中心广场', 11, 1, 0),
       (33003, 33001, '校园公共区域-操场', 12, 1, 0),
       (33004, 33001, '校园公共区域-主干道', 13, 1, 0)
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id),
                        name = VALUES(name),
                        sort_order = VALUES(sort_order),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);
