package com.maou.apptemplateapi.module.user.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maou.apptemplateapi.common.enums.UserRole;
import com.maou.apptemplateapi.common.security.CurrentUser;
import com.maou.apptemplateapi.common.security.JwtTokenService;
import com.maou.apptemplateapi.common.security.LoginType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 两级管理员权限矩阵 + 学生/老师档案增删改查。
 * 一级管理员（SUPER_ADMIN）管基础数据与档案、不派单；二级管理员（ADMIN）派单但看不到档案。
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminUserProfileIntegrationTest {

    private static final long SUPER_ADMIN_ID = 10008L;
    private static final long ADMIN_ID = 10003L;
    private static final long STUDENT_ID = 10001L;
    /** data.sql 预置的待派工单，用于验证一级管理员越权派单被拒 */
    private static final long TICKET_ID = 40001L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void superAdminCanListProfiles() throws Exception {
        mockMvc.perform(get("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .param("page", "1")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.items[0].profileNo").isNotEmpty());
    }

    @Test
    void secondLevelAdminCannotListProfiles() throws Exception {
        mockMvc.perform(get("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void secondLevelAdminCannotMaintainBaseData() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void superAdminCannotAssignTicket() throws Exception {
        mockMvc.perform(post("/api/v1/admin/tickets/{ticketId}/assign", TICKET_ID)
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"workerId":10005,"categoryId":20001,"priority":"MEDIUM","summary":"越权派单"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void shouldRejectDuplicateProfileNo() throws Exception {
        String payload = profilePayload("2023010101", "STUDENT", "重复学号");

        mockMvc.perform(post("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(9703));
    }

    @Test
    void shouldRejectUnknownProfileType() throws Exception {
        mockMvc.perform(post("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload("T9999999", "UNKNOWN", "类型错误")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(9702));
    }

    @Test
    void shouldDropDormBuildingForTeacher() throws Exception {
        String body = mockMvc.perform(post("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileNo":"T2025001","profileType":"TEACHER","realName":"新老师",
                                 "phone":"13800000021","college":"计算机学院","dormBuilding":"学生宿舍A区1栋",
                                 "enabled":1,"remark":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode data = objectMapper.readTree(body).path("data");
        assertThat(data.path("profileType").asText()).isEqualTo("TEACHER");
        assertThat(data.path("dormBuilding").isNull()).as("老师不应保留宿舍楼").isTrue();
    }

    @Test
    void shouldCreateUpdateAndDeleteProfile() throws Exception {
        String created = mockMvc.perform(post("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload("2025099001", "STUDENT", "新同学")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long id = objectMapper.readTree(created).path("data").path("id").asLong();
        assertThat(id).isPositive();

        mockMvc.perform(put("/api/v1/admin/user-profiles/{id}", id)
                        .header("Authorization", bearer(superAdminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"profileNo":"2025099001","profileType":"STUDENT","realName":"改名同学",
                                 "phone":"13800000031","college":"计算机学院","dormBuilding":"学生宿舍C区3栋",
                                 "enabled":1,"remark":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.realName").value("改名同学"))
                .andExpect(jsonPath("$.data.dormBuilding").value("学生宿舍C区3栋"));

        mockMvc.perform(delete("/api/v1/admin/user-profiles/{id}", id)
                        .header("Authorization", bearer(superAdminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        String listed = mockMvc.perform(get("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(superAdminToken()))
                        .param("keyword", "2025099001")
                        .param("page", "1")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(objectMapper.readTree(listed).path("data").path("total").asLong())
                .as("删除后不应再出现在列表中")
                .isZero();
    }

    @Test
    void studentsCannotReachProfileApi() throws Exception {
        mockMvc.perform(get("/api/v1/admin/user-profiles")
                        .header("Authorization", bearer(token(STUDENT_ID, "student01", UserRole.STUDENT))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
    }

    private String profilePayload(String profileNo, String profileType, String realName) {
        return """
                {"profileNo":"%s","profileType":"%s","realName":"%s",
                 "phone":"13800000009","college":"计算机学院","dormBuilding":"学生宿舍A区1栋",
                 "enabled":1,"remark":null}
                """.formatted(profileNo, profileType, realName);
    }

    private String superAdminToken() {
        return token(SUPER_ADMIN_ID, "admin00", UserRole.SUPER_ADMIN);
    }

    private String adminToken() {
        return token(ADMIN_ID, "admin01", UserRole.ADMIN);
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
