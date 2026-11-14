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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 列表排序口径（指导师需求：报修单日期最早的排最上面）。
 * 走真实接口验证 sort 参数在三个角色列表都生效，且默认值就是「最早优先」。
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketListSortTest {

    private static final long ADMIN_ID = 10003L;
    private static final long STUDENT_ID = 10001L;
    private static final long WORKER_ID = 10005L;

    /** 三条不同创建时间的工单，便于断言顺序 */
    private static final long OLDEST_TICKET_ID = 79101L;
    private static final long MIDDLE_TICKET_ID = 79102L;
    private static final long NEWEST_TICKET_ID = 79103L;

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
        LocalDateTime base = LocalDateTime.now().minusDays(3);
        insertTicket(OLDEST_TICKET_ID, base, "最早报修：走廊灯不亮");
        insertTicket(MIDDLE_TICKET_ID, base.plusDays(1), "中间报修：水龙头漏水");
        insertTicket(NEWEST_TICKET_ID, base.plusDays(2), "最新报修：门锁打不开");
    }

    @Test
    void adminListDefaultsToOldestFirst() throws Exception {
        List<Long> ids = queryIds("/api/v1/admin/tickets?page=1&size=50", adminToken());

        assertAscending(ids, "默认排序即最早优先");
    }

    @Test
    void adminListSupportsNewestFirst() throws Exception {
        List<Long> ids = queryIds("/api/v1/admin/tickets?page=1&size=50&sort=newest", adminToken());

        assertDescending(ids, "sort=newest 时最新报修排最上面");
    }

    @Test
    void studentListHonoursSortParam() throws Exception {
        List<Long> oldest = queryIds("/api/v1/student/tickets?page=1&size=50&sort=oldest", studentToken());
        List<Long> newest = queryIds("/api/v1/student/tickets?page=1&size=50&sort=newest", studentToken());

        assertAscending(oldest, "学生列表 oldest 顺序");
        assertDescending(newest, "学生列表 newest 顺序");
    }

    @Test
    void workerListHonoursSortParam() throws Exception {
        List<Long> oldest = queryIds("/api/v1/worker/tickets?page=1&size=50&sort=oldest", workerToken());
        List<Long> newest = queryIds("/api/v1/worker/tickets?page=1&size=50&sort=newest", workerToken());

        assertAscending(oldest, "维修员列表 oldest 顺序");
        assertDescending(newest, "维修员列表 newest 顺序");
    }

    @Test
    void unknownSortFallsBackToOldest() throws Exception {
        List<Long> ids = queryIds("/api/v1/admin/tickets?page=1&size=50&sort=whatever", adminToken());

        assertAscending(ids, "非法排序值按最早优先兜底");
    }

    private List<Long> queryIds(String uri, String token) throws Exception {
        String body = mockMvc.perform(get(uri).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : objectMapper.readTree(body).path("data").path("items")) {
            ids.add(item.path("id").asLong());
        }
        return ids;
    }

    /**
     * 只比较本次插入的三条工单的相对顺序，避免受 data.sql 预置工单（created_at 为上下文启动时刻）干扰。
     */
    private void assertAscending(List<Long> ids, String message) {
        assertThat(positionOf(ids, OLDEST_TICKET_ID)).as(message).isLessThan(positionOf(ids, MIDDLE_TICKET_ID));
        assertThat(positionOf(ids, MIDDLE_TICKET_ID)).as(message).isLessThan(positionOf(ids, NEWEST_TICKET_ID));
    }

    private void assertDescending(List<Long> ids, String message) {
        assertThat(positionOf(ids, NEWEST_TICKET_ID)).as(message).isLessThan(positionOf(ids, MIDDLE_TICKET_ID));
        assertThat(positionOf(ids, MIDDLE_TICKET_ID)).as(message).isLessThan(positionOf(ids, OLDEST_TICKET_ID));
    }

    private int positionOf(List<Long> ids, long ticketId) {
        int index = ids.indexOf(ticketId);
        assertThat(index).as("工单 %s 应出现在列表中", ticketId).isNotNegative();
        return index;
    }

    private void insertTicket(long ticketId, LocalDateTime createdAt, String summary) {
        RepairTicket ticket = new RepairTicket();
        ticket.setId(ticketId);
        ticket.setStudentId(STUDENT_ID);
        ticket.setLocationId(30002L);
        ticket.setCategoryId(20001L);
        ticket.setDescription(summary);
        ticket.setContactPhone("13800000001");
        ticket.setSummary(summary);
        ticket.setPriority("MEDIUM");
        ticket.setStatus("ASSIGNED");
        ticket.setAssignedWorkerId(WORKER_ID);
        ticket.setAssignedAt(createdAt.plusHours(1));
        ticket.setSlaDeadlineAt(createdAt.plusHours(24));
        ticket.setCreatedAt(createdAt);
        ticket.setUpdatedAt(createdAt);
        ticket.setDeleted(0);
        ticketMapper.insert(ticket);
    }

    private String adminToken() {
        return token(ADMIN_ID, "admin01", UserRole.ADMIN);
    }

    private String studentToken() {
        return token(STUDENT_ID, "student01", UserRole.STUDENT);
    }

    private String workerToken() {
        return token(WORKER_ID, "worker02", UserRole.WORKER);
    }

    private String token(long principalId, String subject, UserRole role) {
        return jwtTokenService.generateToken(CurrentUser.builder()
                .principalId(principalId)
                .subject(subject)
                .loginType(LoginType.PASSWORD)
                .roleCode(role.name())
                .organizationId(null)
                .build());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
