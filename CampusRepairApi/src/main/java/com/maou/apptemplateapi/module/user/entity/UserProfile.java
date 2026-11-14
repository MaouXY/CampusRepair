package com.maou.apptemplateapi.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生/老师信息档案：仅供管理员维护与查看，不参与登录认证。
 * 报修、评价等业务仍由 user_account 中的登录账号承担。
 */
@Getter
@Setter
@TableName("repair_user_profile")
public class UserProfile {

    private Long id;
    /** 学号 / 工号 */
    private String profileNo;
    /** STUDENT=学生 / TEACHER=老师 */
    private String profileType;
    private String realName;
    private String phone;
    /** 院系 / 班级 */
    private String college;
    /** 宿舍楼（学生） */
    private String dormBuilding;
    private Integer enabled;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
