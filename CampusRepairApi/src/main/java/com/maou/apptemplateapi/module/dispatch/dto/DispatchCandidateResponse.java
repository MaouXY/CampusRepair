package com.maou.apptemplateapi.module.dispatch.dto;

import java.math.BigDecimal;
import java.util.List;

public record DispatchCandidateResponse(
        Long workerId,
        String workerName,
        String departmentName,
        /** 工种类别，如 水电 / 电子器械 */
        List<String> workTypes,
        /** 责任区，如 宿舍区 / 公共区域 */
        List<String> dutyAreas,
        List<String> skillTags,
        Integer activeOrderCount,
        Integer maxActiveOrders,
        BigDecimal skillScore,
        BigDecimal departmentScore,
        BigDecimal dutyAreaScore,
        BigDecimal workloadScore,
        BigDecimal qualityScore,
        BigDecimal penaltyScore,
        BigDecimal totalScore,
        String ruleReason,
        Boolean aiRecommended
) {
}
