-- ============================================================
-- 27 一级管理员账号 + 学生/老师档案演示数据
-- 依赖：26_schema_user_profile.sql
-- 幂等：均使用 INSERT ... ON DUPLICATE KEY UPDATE
-- ============================================================
USE campus_repair;

-- 一级管理员 admin00（只负责基础数据与学生/老师档案，不参与派单）
INSERT INTO user_account (id, username, password_hash, real_name, phone, role_code, enabled, deleted)
VALUES (12009, 'admin00', '{noop}123456', '一级管理员', '13800000009', 'SUPER_ADMIN', 1, 0)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name),
                        phone = VALUES(phone),
                        role_code = VALUES(role_code),
                        enabled = VALUES(enabled),
                        deleted = VALUES(deleted);

-- 学生档案（含宿舍楼）
INSERT INTO repair_user_profile (id, profile_no, profile_type, real_name, phone, college, dorm_building, enabled, remark, deleted)
VALUES (51001, '2023010101', 'STUDENT', '张同学', '13800000001', '计算机学院-软件2301', '学生宿舍A区2栋', 1, '班长', 0),
       (51002, '2023010102', 'STUDENT', '林同学', '13800000002', '计算机学院-软件2301', '学生宿舍A区2栋', 1, NULL, 0),
       (51003, '2023010205', 'STUDENT', '王同学', '13800000003', '机械工程学院-机电2302', '学生宿舍A区4栋', 1, NULL, 0),
       (51004, '2023020311', 'STUDENT', '陈同学', '13800000004', '外国语学院-英语2303', '学生宿舍B区1栋', 1, '走读申请待审', 0),
       (51005, '2023030118', 'STUDENT', '刘同学', '13800000005', '电子信息学院-电信2301', '学生宿舍B区3栋', 1, NULL, 0),
       (51006, '2022040222', 'STUDENT', '赵同学', '13800000006', '计算机学院-网络2202', '学生宿舍C区1栋', 1, NULL, 0),
       (51007, '2023050107', 'STUDENT', '孙同学', '13800000007', '土木工程学院-土木2301', '学生宿舍C区2栋', 1, '已申请换宿', 0),
       (51008, '2022060133', 'STUDENT', '周同学', '13800000010', '数学学院-统计2201', '学生宿舍B区2栋', 0, '休学中', 0)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name),
                        phone = VALUES(phone),
                        college = VALUES(college),
                        dorm_building = VALUES(dorm_building),
                        enabled = VALUES(enabled),
                        remark = VALUES(remark),
                        deleted = VALUES(deleted);

-- 老师档案（无宿舍楼）
INSERT INTO repair_user_profile (id, profile_no, profile_type, real_name, phone, college, dorm_building, enabled, remark, deleted)
VALUES (52001, 'T2019007', 'TEACHER', '刘老师', '13800000011', '计算机学院', NULL, 1, '软件2301 班主任', 0),
       (52002, 'T2016042', 'TEACHER', '吴老师', '13800000012', '机械工程学院', NULL, 1, NULL, 0),
       (52003, 'T2021035', 'TEACHER', '郑老师', '13800000013', '电子信息学院', NULL, 1, '实验实训中心负责人', 0),
       (52004, 'T2014019', 'TEACHER', '何老师', '13800000014', '外国语学院', NULL, 0, '已调离', 0)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name),
                        phone = VALUES(phone),
                        college = VALUES(college),
                        dorm_building = VALUES(dorm_building),
                        enabled = VALUES(enabled),
                        remark = VALUES(remark),
                        deleted = VALUES(deleted);
