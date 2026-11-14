package com.maou.apptemplateapi.module.user.dto;

import java.time.LocalDateTime;

/**
 * 学生/老师信息档案的返回结构。
 *
 * @param id           主键
 * @param profileNo    学号或工号
 * @param profileType  档案类型：STUDENT / TEACHER
 * @param realName     姓名
 * @param phone        联系电话
 * @param college      院系或班级
 * @param dormBuilding 宿舍楼
 * @param enabled      1 启用 / 0 停用
 * @param remark       备注
 * @param createdAt    创建时间
 * @param updatedAt    更新时间
 */
public record AdminUserProfileResponse(
        Long id,
        String profileNo,
        String profileType,
        String realName,
        String phone,
        String college,
        String dormBuilding,
        Integer enabled,
        String remark,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
