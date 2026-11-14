package com.maou.apptemplateapi.module.ticket.dto;

import java.util.List;

public record WorkerTodayOverviewResponse(
        Long assigned,
        Long processing,
        /** 缺料待料中的工单数（SLA 暂停计时）。 */
        Long waitingMaterial,
        Long waitingConfirm,
        Long overdue,
        List<TicketSummaryResponse> dueTodayTickets
) {
}
