package com.maou.apptemplateapi.module.ticket.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maou.apptemplateapi.common.enums.UserRole;
import com.maou.apptemplateapi.common.security.CurrentUser;
import com.maou.apptemplateapi.common.security.JwtTokenService;
import com.maou.apptemplateapi.common.security.LoginType;
import com.maou.apptemplateapi.module.ticket.entity.RepairTicket;
import com.maou.apptemplateapi.module.ticket.mapper.RepairTicketMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 缺料待料流程：上报缺料 → 学生确认已知晓 → 材料到货恢复。
 *
 * <p>核心口径：待料期间 SLA 暂停（不计超时、不占派单负载），恢复时把待料时长顺延到 deadline 上。
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketMaterialFlowTest {

    private static final long WORKER_ID = 10005L;
    private static final long STUDENT_ID = 10001L;
    private static final long OTHER_STUDENT_ID = 10004L;
    private static final long TICKET_ID = 78201L;
    private static final long OTHER_WORKER_TICKET_ID = 78202L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RepairTicketMapper ticketMapper;

    @BeforeEach
    void setUp() {
        // SLA 已过期的处理中工单：用它验证「转入待料后不再算超时」
        insertTicket(TICKET_ID, "PROCESSING", WORKER_ID, LocalDateTime.now().minusHours(1));
        insertTicket(OTHER_WORKER_TICKET_ID, "PROCESSING", 10002L, LocalDateTime.now().plusHours(4));
    }

    @Test
    void shouldPauseSlaWhenReportingMaterial() throws Exception {
        reportMaterial(TICKET_ID, "配电箱空开烧毁，需等新型号到货");

        RepairTicket ticket = ticketMapper.selectById(TICKET_ID);
        assertThat(ticket.getStatus()).as("上报缺料后进入待料状态").isEqualTo("WAITING_MATERIAL");
        assertThat(ticket.getMaterialReason()).isEqualTo("配电箱空开烧毁，需等新型号到货");
        assertThat(ticket.getMaterialPendingAt()).isNotNull();
        assertThat(ticket.getMaterialAckAt()).isNull();

        JsonNode detail = data(mockMvc.perform(get("/api/v1/worker/tickets/" + TICKET_ID)
                        .header("Authorization", bearer(workerToken())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(detail.path("materialPending").asBoolean()).isTrue();
        assertThat(detail.path("slaOverdue").asBoolean())
                .as("待料期间 SLA 暂停，即使 deadline 已过也不算超时")
                .isFalse();
    }

    @Test
    void shouldExcludeMaterialTicketFromOverdueFilterAndWorkload() throws Exception {
        reportMaterial(TICKET_ID, "缺水泵密封圈");

        List<Long> overdueIds = new ArrayList<>();
        String overdueBody = mockMvc.perform(get("/api/v1/worker/tickets")
                        .header("Authorization", bearer(workerToken()))
                        .param("page", "1").param("size", "50").param("overdue", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        for (JsonNode item : data(overdueBody).path("items")) {
            overdueIds.add(item.path("id").asLong());
        }
        assertThat(overdueIds).as("待料工单不应出现在超时筛选里").doesNotContain(TICKET_ID);

        String overview = mockMvc.perform(get("/api/v1/worker/tickets/today-overview")
                        .header("Authorization", bearer(workerToken())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode overviewData = data(overview);
        assertThat(overviewData.path("waitingMaterial").asLong()).as("工作台单独统计待料数").isEqualTo(1);
        assertThat(overviewData.path("overdue").asLong()).as("待料不算超时").isZero();
        assertThat(ticketIds(overviewData.path("dueTodayTickets")))
                .as("待料工单不出现在今日到期列表里")
                .doesNotContain(TICKET_ID);
    }

    @Test
    void shouldExtendSlaDeadlineByPendingDurationOnResume() throws Exception {
        LocalDateTime originalDeadline = ticketMapper.selectById(TICKET_ID).getSlaDeadlineAt();
        reportMaterial(TICKET_ID, "缺专用扳手");
        // 模拟已等待两小时：把待料起点前移，避免测试真的等
        RepairTicket pending = ticketMapper.selectById(TICKET_ID);
        pending.setMaterialPendingAt(LocalDateTime.now().minusHours(2));
        ticketMapper.updateById(pending);

        JsonNode resumed = data(mockMvc.perform(post("/api/v1/worker/tickets/" + TICKET_ID + "/material/resume")
                        .header("Authorization", bearer(workerToken())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));

        assertThat(resumed.path("status").asText()).isEqualTo("PROCESSING");
        assertThat(resumed.path("materialPending").asBoolean()).isFalse();

        RepairTicket after = ticketMapper.selectById(TICKET_ID);
        assertThat(after.getMaterialPendingAt()).isNull();
        assertThat(after.getMaterialPendingSeconds())
                .as("累计待料时长应接近 2 小时")
                .isGreaterThanOrEqualTo(Duration.ofHours(2).toSeconds());
        long extensionSeconds = Duration.between(originalDeadline, after.getSlaDeadlineAt()).getSeconds();
        assertThat(extensionSeconds)
                .as("SLA 截止时间应顺延出与待料等长的时长")
                .isGreaterThanOrEqualTo(Duration.ofHours(2).toSeconds());
        assertThat(after.getSlaDeadlineAt()).isAfter(originalDeadline);
    }

    @Test
    void shouldAllowStudentAcknowledgeOnceAndRejectOthers() throws Exception {
        reportMaterial(TICKET_ID, "缺配电箱空开");

        JsonNode acked = data(mockMvc.perform(post("/api/v1/student/tickets/" + TICKET_ID + "/material/ack")
                        .header("Authorization", bearer(studentToken(STUDENT_ID, "student01"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(acked.path("materialAckAt").isNull()).as("确认后应有确认时间").isFalse();
        assertThat(acked.path("status").asText()).as("确认不改变工单状态").isEqualTo("WAITING_MATERIAL");
        LocalDateTime firstAckAt = ticketMapper.selectById(TICKET_ID).getMaterialAckAt();

        // 重复确认幂等：不报错、不覆盖首次确认时间
        mockMvc.perform(post("/api/v1/student/tickets/" + TICKET_ID + "/material/ack")
                        .header("Authorization", bearer(studentToken(STUDENT_ID, "student01"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        assertThat(ticketMapper.selectById(TICKET_ID).getMaterialAckAt())
                .as("重复确认不应改写首次确认时间")
                .isEqualTo(firstAckAt);

        // 非属主学生确认 → 拒绝
        mockMvc.perform(post("/api/v1/student/tickets/" + TICKET_ID + "/material/ack")
                        .header("Authorization", bearer(studentToken(OTHER_STUDENT_ID, "student02"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(9603));
    }

    @Test
    void shouldRejectReportingMaterialOnTicketNotAssignedToWorker() throws Exception {
        mockMvc.perform(post("/api/v1/worker/tickets/" + OTHER_WORKER_TICKET_ID + "/material")
                        .header("Authorization", bearer(workerToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"越权上报\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(9603));
    }

    private void reportMaterial(long ticketId, String reason) throws Exception {
        mockMvc.perform(post("/api/v1/worker/tickets/" + ticketId + "/material")
                        .header("Authorization", bearer(workerToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("reason", reason))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void insertTicket(long ticketId, String status, long workerId, LocalDateTime slaDeadline) {
        RepairTicket ticket = new RepairTicket();
        ticket.setId(ticketId);
        ticket.setStudentId(STUDENT_ID);
        ticket.setLocationId(30002L);
        ticket.setCategoryId(20001L);
        ticket.setDescription("待料流程测试工单：" + ticketId);
        ticket.setContactPhone("13800000001");
        ticket.setSummary("待料流程测试：" + ticketId);
        ticket.setPriority("MEDIUM");
        ticket.setStatus(status);
        ticket.setAssignedWorkerId(workerId);
        ticket.setAssignedAt(slaDeadline.minusHours(1));
        ticket.setSlaDeadlineAt(slaDeadline);
        ticket.setMaterialPendingSeconds(0L);
        ticket.setDeleted(0);
        ticketMapper.insert(ticket);
    }

    private JsonNode data(String body) throws Exception {
        return objectMapper.readTree(body).path("data");
    }

    private List<Long> ticketIds(JsonNode items) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : items) {
            ids.add(item.path("id").asLong());
        }
        return ids;
    }

    private String workerToken() {
        return token(WORKER_ID, "worker02", UserRole.WORKER);
    }

    private String studentToken(long studentId, String username) {
        return token(studentId, username, UserRole.STUDENT);
    }

    private String token(long userId, String username, UserRole role) {
        return jwtTokenService.generateToken(CurrentUser.builder()
                .principalId(userId)
                .subject(username)
                .loginType(LoginType.PASSWORD)
                .roleCode(role.name())
                .organizationId(null)
                .build());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
