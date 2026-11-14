package com.maou.apptemplateapi.common.enums;

import java.util.Arrays;

public enum UserRole {
    STUDENT,
    WORKER,
    /** 二级管理员：负责工单审核与派单（可跨分类调度），无权查看学生/老师档案 */
    ADMIN,
    /** 一级管理员：负责基础数据与学生/老师/师傅信息维护，不参与派单 */
    SUPER_ADMIN;

    public static UserRole fromCode(String code) {
        return Arrays.stream(values())
                .filter(role -> role.name().equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role code: " + code));
    }

    /** 是否属于管理员序列（一级或二级） */
    public boolean isAdmin() {
        return this == ADMIN || this == SUPER_ADMIN;
    }
}
