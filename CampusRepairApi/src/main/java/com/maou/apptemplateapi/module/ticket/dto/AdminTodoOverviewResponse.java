package com.maou.apptemplateapi.module.ticket.dto;

import java.util.List;

public record AdminTodoOverviewResponse(
        Long pendingReview,
        Long returned,
        Long overdue,
        Long urged,
        Long waitingConfirm,
        /** 缺料待料中的工单数（SLA 暂停计时，不计超时）。 */
        Long waitingMaterial,
        /** 待料中但学生尚未确认已知晓的数量，便于管理员提醒学生查看。 */
        Long materialUnacked,
        List<TicketSummaryResponse> latestTickets
) {
}
