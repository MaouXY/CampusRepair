USE campus_repair;

-- 学生/老师免登录档案：只作为信息档案维护，不参与登录认证
CREATE TABLE IF NOT EXISTS repair_user_profile (
  id BIGINT NOT NULL COMMENT '主键',
  profile_no VARCHAR(32) NOT NULL COMMENT '学号/工号',
  profile_type VARCHAR(16) NOT NULL COMMENT 'STUDENT=学生 / TEACHER=老师',
  real_name VARCHAR(64) NOT NULL COMMENT '姓名',
  phone VARCHAR(32) NULL COMMENT '联系电话',
  college VARCHAR(128) NULL COMMENT '院系/班级',
  dorm_building VARCHAR(64) NULL COMMENT '宿舍楼（学生）',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  remark VARCHAR(255) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_repair_user_profile_no (profile_no),
  KEY idx_repair_user_profile_type (profile_type, enabled)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学生/老师信息档案（免登录）';
