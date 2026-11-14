package com.maou.apptemplateapi.module.ticket.dto;

import java.time.LocalDateTime;

public record TicketSummaryResponse(
        Long id,
        String status,
        String priority,
        Long studentId,
        String studentName,
        Long locationId,
        String locationName,
        Long categoryId,
        String categoryName,
        Long assignedWorkerId,
        String assignedWorkerName,
        String summary,
        LocalDateTime slaDeadlineAt,
        Boolean slaOverdue,
        LocalDateTime urgedAt,
        /** 是否处于缺料待料（SLA 暂停计时）。 */
        Boolean materialPending,
        /** 学生确认已知晓的时间，未确认时为 null。 */
        LocalDateTime materialAckAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
