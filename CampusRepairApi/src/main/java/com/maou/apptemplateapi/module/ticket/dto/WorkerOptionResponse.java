package com.maou.apptemplateapi.module.ticket.dto;

import java.util.List;

public record WorkerOptionResponse(
        Long id,
        String username,
        String realName,
        String phone,
        String departmentName,
        /** 工种类别，如 水电 / 电子器械 */
        List<String> workTypes,
        /** 责任区，如 宿舍区 / 公共区域 */
        List<String> dutyAreas,
        List<String> skillTags,
        Integer activeOrderCount,
        Integer maxActiveOrders
) {
}
