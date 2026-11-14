package com.maou.apptemplateapi.module.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("repair_ticket")
public class RepairTicket {

    private Long id;
    private Long studentId;
    private Long locationId;
    private Long categoryId;
    private String description;
    private String contactPhone;
    private String summary;
    private String priority;
    private String status;
    private Long assignedWorkerId;
    private Long assignedAdminId;
    private LocalDateTime assignedAt;
    private String rejectReason;
    private String returnReason;
    private String processResult;
    private String processRemark;
    private LocalDateTime processedAt;
    private LocalDateTime slaDeadlineAt;
    private LocalDateTime urgedAt;
    private Long urgedBy;
    private String urgeRemark;
    /** 缺料待料原因说明（维修员上报）。 */
    private String materialReason;
    /** 预计材料到货时间（可选）。 */
    private LocalDateTime materialExpectedAt;
    /** 本次进入待料的时间；恢复处理时清空。必须能写回 null，故用 ALWAYS 策略。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime materialPendingAt;
    /** 累计待料时长（秒），SLA 截止时间已按该时长顺延。 */
    private Long materialPendingSeconds;
    /** 学生确认已知晓缺料说明的时间。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime materialAckAt;
    /** 确认已知晓的学生ID。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long materialAckBy;
    private String reportImageUrls;
    private String resultImageUrls;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
