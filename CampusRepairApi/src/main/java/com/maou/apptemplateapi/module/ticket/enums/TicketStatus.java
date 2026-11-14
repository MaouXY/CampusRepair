package com.maou.apptemplateapi.module.ticket.enums;

public enum TicketStatus {
    PENDING_REVIEW,
    ASSIGNED,
    PROCESSING,
    /** 缺料待料（挂起）：维修员已到场但材料不足，工单暂停 SLA 计时，材料到货后恢复处理。 */
    WAITING_MATERIAL,
    WAITING_CONFIRM,
    COMPLETED,
    REJECTED,
    RETURNED
}
