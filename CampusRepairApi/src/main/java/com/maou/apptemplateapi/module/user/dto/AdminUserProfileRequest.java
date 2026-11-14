package com.maou.apptemplateapi.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学生/老师信息档案的维护入参。档案不参与登录，报修与登录仍走 user_account。
 *
 * @param profileNo    学号或工号，全局唯一
 * @param profileType  档案类型：STUDENT 学生 / TEACHER 老师
 * @param realName     姓名
 * @param phone        联系电话，选填
 * @param college      院系或班级，选填
 * @param dormBuilding 宿舍楼，仅学生填写；老师留空
 * @param enabled      1 启用 / 0 停用
 * @param remark       备注，选填
 */
public record AdminUserProfileRequest(
        @NotBlank @Size(max = 32) String profileNo,
        @NotBlank @Size(max = 16) String profileType,
        @NotBlank @Size(max = 64) String realName,
        @Size(max = 32) String phone,
        @Size(max = 128) String college,
        @Size(max = 64) String dormBuilding,
        @NotNull Integer enabled,
        @Size(max = 255) String remark
) {
}
