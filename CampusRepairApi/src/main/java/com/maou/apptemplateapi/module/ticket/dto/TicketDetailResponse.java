package com.maou.apptemplateapi.module.ticket.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TicketDetailResponse(
        Long id,
        String status,
        String priority,
        Long studentId,
        String studentName,
        Long locationId,
        String locationName,
        Long categoryId,
        String categoryName,
        String description,
        String contactPhone,
        String summary,
        Long assignedWorkerId,
        String assignedWorkerName,
        Long assignedAdminId,
        String assignedAdminName,
        LocalDateTime assignedAt,
        String rejectReason,
        String returnReason,
        String processResult,
        String processRemark,
        LocalDateTime processedAt,
        LocalDateTime slaDeadlineAt,
        Boolean slaOverdue,
        LocalDateTime urgedAt,
        Long urgedBy,
        String urgeRemark,
        /** 缺料待料原因说明。 */
        String materialReason,
        /** 预计材料到货时间。 */
        LocalDateTime materialExpectedAt,
        /** 本次进入待料的时间，恢复处理后退回 null。 */
        LocalDateTime materialPendingAt,
        /** 累计待料时长（秒）。 */
        Long materialPendingSeconds,
        /** 学生确认已知晓的时间。 */
        LocalDateTime materialAckAt,
        /** 是否处于缺料待料（SLA 暂停计时）。 */
        Boolean materialPending,
        String reportImageUrls,
        String resultImageUrls,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TicketFlowResponse> flows,
        TicketEvaluationResponse evaluation
) {
}
