package com.maou.apptemplateapi.module.dispatch.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("worker_profile")
public class WorkerProfile {

    @TableId("worker_id")
    private Long workerId;
    private String departmentName;
    /** 工种类别（JSON 数组字符串），如 ["水电","门窗家具"] */
    private String workTypes;
    /** 责任区（JSON 数组字符串），如 ["宿舍区","教学区"] */
    private String dutyAreas;
    private String skillTags;
    private Integer dispatchEnabled;
    private Integer maxActiveOrders;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
