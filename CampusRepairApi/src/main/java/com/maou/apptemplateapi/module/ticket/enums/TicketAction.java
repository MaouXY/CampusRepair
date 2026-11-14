package com.maou.apptemplateapi.module.ticket.enums;

public enum TicketAction {
    CREATE,
    ASSIGN,
    REJECT,
    ACCEPT,
    SUBMIT_RESULT,
    EVALUATE,
    RESUBMIT,
    REQUEST_REWORK,
    WORKER_RETURN,
    /** 维修员上报缺料，工单转入待料（挂起）。 */
    REPORT_MATERIAL,
    /** 材料到货，维修员恢复处理。 */
    RESUME_MATERIAL,
    /** 学生确认已知晓缺料说明（不阻塞流程）。 */
    ACK_MATERIAL,
    URGE
}
