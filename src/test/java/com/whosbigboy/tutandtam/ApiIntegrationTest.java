package com.whosbigboy.tutandtam;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Сквозные проверки API на H2: роли, валидация, отчёты, туристский доступ.
 * Демо-данные создаются сидером (CN-2026-001, manager@tutandtam.ru/manager123).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final String MANAGER_EMAIL = "manager@tutandtam.ru";
    private static final String MANAGER_PASSWORD = "manager123";
    private static final String GUIDE_EMAIL = "guide@tutandtam.ru";
    private static final String GUIDE_PASSWORD = "guide123";
    private static final String CONTRACT = "CN-2026-001";
    private static final String ALTAI_TOUR = "00000000-0000-0000-0000-000000000101";

    @Autowired
    private MockMvc mvc;

    private String token(String path, String email, String password) throws Exception {
        String body = mvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String managerToken() throws Exception {
        return token("/api/auth/manager/login", MANAGER_EMAIL, MANAGER_PASSWORD);
    }

    private String touristToken() throws Exception {
        String contract = mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andReturn().getResponse().getContentAsString();
        String touristId = JsonPath.read(contract, "$.members[0].touristId");
        String login = mvc.perform(post("/api/auth/tourist/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\",\"touristId\":\"" + touristId + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(login, "$.token");
    }

    @Test
    void publicEndpointsWorkWithoutToken() throws Exception {
        mvc.perform(get("/api/auth/tours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tourId").exists());
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousRequestGets401() throws Exception {
        mvc.perform(get("/api/manager/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Требуется аутентификация"));
    }

    @Test
    void managerSeesDashboardAfterLogin() throws Exception {
        String token = managerToken();
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTours").isNumber())
                .andExpect(jsonPath("$.groups").isArray())
                .andExpect(jsonPath("$.upcomingEvents").isArray());
    }

    @Test
    void guideCannotReachManagerApi() throws Exception {
        String token = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void managerCannotUseTouristApi() throws Exception {
        String token = managerToken();
        mvc.perform(get("/api/tourists/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void touristSeesOwnTourAndGroup() throws Exception {
        String token = touristToken();
        mvc.perform(get("/api/tourists/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tourName").value("Алтай: тропа к Белухе"))
                .andExpect(jsonPath("$.events").isArray());
        mvc.perform(get("/api/tourists/me/group").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.participants").value(4));
    }

    @Test
    void guideSeesOwnGroupAndTour() throws Exception {
        String token = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(get("/api/guides/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tourName").exists());
    }

    @Test
    void contractCheckRejectsUnknownContract() throws Exception {
        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"CN-0000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(false))
                .andExpect(jsonPath("$.members").isEmpty());
    }

    @Test
    void touristLoginRequiresTouristFromContract() throws Exception {
        mvc.perform(post("/api/auth/tourist/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\",\"touristId\":\"unknown-id\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPaginationIsRejected() throws Exception {
        mvc.perform(get("/api/manager/tours?page=-1").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/tours?size=500").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validationErrorsContainFieldNames() throws Exception {
        mvc.perform(post("/api/manager/tours")
                        .header("Authorization", "Bearer " + managerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void deletingTouristWithGroupIsConflict() throws Exception {
        mvc.perform(delete("/api/manager/tourists/00000000-0000-0000-0000-000000000401")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isConflict());
    }

    @Test
    void timelineReturnsColorStatuses() throws Exception {
        mvc.perform(get("/api/manager/tours/" + ALTAI_TOUR + "/timeline")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[0].colorStatus").exists())
                .andExpect(jsonPath("$.points[0].statusLabel").exists());
    }

    @Test
    void managerCanRenameSelf() throws Exception {
        String token = managerToken();
        String body = mvc.perform(get("/api/manager/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(MANAGER_EMAIL))
                .andReturn().getResponse().getContentAsString();
        String original = JsonPath.read(body, "$.fio");

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"  Анна Тестова  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fio").value("Анна Тестова"));

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fio").exists());

        String guideToken = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + guideToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"Гид\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"" + original + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fio").value(original));
    }

    @Test
    void eventsListWorksWithoutDateFilters() throws Exception {
        mvc.perform(get("/api/manager/events")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").exists());
    }

    @Test
    void tourReportIsXlsx() throws Exception {
        byte[] report = mvc.perform(get("/api/manager/reports/tour/" + ALTAI_TOUR)
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(report).startsWith((byte) 'P', (byte) 'K');
        assertThat(report.length).isGreaterThan(1000);
    }

    @Test
    void tourReportCanBeDocx() throws Exception {
        byte[] report = mvc.perform(get("/api/manager/reports/tour/" + ALTAI_TOUR + "?format=docx&ai=false")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(report).startsWith((byte) 'P', (byte) 'K');
        assertThat(report.length).isGreaterThan(1000);
    }

    @Test
    void journalAllowsSameEventAtDifferentTimes() throws Exception {
        String token = managerToken();
        String payload = "{\"tourId\":\"" + ALTAI_TOUR + "\","
                + "\"eventId\":\"00000000-0000-0000-0000-000000000202\","
                + "\"status\":0,\"startDate\":\"2026-12-12T08:00:00Z\","
                + "\"finishDate\":\"2026-12-12T09:00:00Z\"}";
        String body = mvc.perform(post("/api/manager/journal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventDate").value("2026-12-12T08:00:00Z"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(post("/api/manager/journal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/manager/journal/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void periodReportValidatesDates() throws Exception {
        mvc.perform(get("/api/manager/reports/period?from=2027-02-01&to=2027-01-01&tourIds=" + ALTAI_TOUR)
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/reports/period?from=2026-01-01&to=2027-01-01")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supportTicketFlowWorks() throws Exception {
        String token = touristToken();
        mvc.perform(post("/api/tourists/me/support")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Нужна помощь с трансфером\"}"))
                .andExpect(status().isAccepted());
        mvc.perform(get("/api/manager/support-tickets").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].message").exists());
    }

    @Test
    void feedbackRequiresFinishedTour() throws Exception {
        String token = touristToken();
        mvc.perform(post("/api/tourists/me/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tourId\":\"" + ALTAI_TOUR + "\",\"rating\":5,\"text\":\"Отлично\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Оставить отзыв можно только после завершения тура"));
    }

    @Test
    void expiredOrBrokenTokenIsRejected() throws Exception {
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTokenImmediately() throws Exception {
        String token = managerToken();
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // Тот же токен больше не принимается, хотя срок его действия ещё не истёк.
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        // Повторный logout и новый вход не ломаются.
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        String fresh = managerToken();
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + fresh))
                .andExpect(status().isOk());
    }

    @Test
    void managerCanRegisterAndLoginWithGeneratedPassword() throws Exception {
        String email = "new.manager." + java.util.UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String body = mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"  Павел  Смирнов \",\"email\":\"" + email.toUpperCase() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.password").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String password = JsonPath.read(body, "$.password");
        assertThat(password).hasSizeGreaterThanOrEqualTo(12);
        assertThat(password).doesNotContain(" ");

        mvc.perform(post("/api/auth/manager/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.role").value("MANAGER"));

        mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"Павел Смирнов\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Менеджер с такой почтой уже зарегистрирован"));
    }

    @Test
    void managerRegistrationValidatesFields() throws Exception {
        mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"   \",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fio").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }
}
