package com.maou.apptemplateapi.module.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminWorkerRequest(
        @NotBlank @Size(max = 64) String username,
        @Size(max = 64) String password,
        @NotBlank @Size(max = 64) String realName,
        @Size(max = 32) String phone,
        @NotNull Integer enabled,
        @NotBlank @Size(max = 64) String departmentName,
        /** 工种类别，如 ["水电","门窗家具"]；为空表示未分类 */
        List<@Size(max = 32) String> workTypes,
        /** 责任区，如 ["宿舍区","公共区域"]；为空表示不限区域 */
        List<@Size(max = 32) String> dutyAreas,
        List<@Size(max = 32) String> skillTags,
        @NotNull Integer dispatchEnabled,
        @NotNull Integer maxActiveOrders
) {
}
