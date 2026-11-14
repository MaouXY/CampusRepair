package com.maou.apptemplateapi.module.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 维修员上报缺料，工单转入待料（挂起）。
 *
 * @param reason     缺料原因，必填，会展示给学生并写入流转记录
 * @param expectedAt 预计材料到货时间，选填，仅用于展示与排序提示
 */
public record TicketMaterialRequest(
        @NotBlank @Size(max = 500) String reason,
        LocalDateTime expectedAt
) {
}
