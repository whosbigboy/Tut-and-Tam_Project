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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContractApiIntegrationTest {

    private static final String DAGESTAN = "00000000-0000-0000-0000-000000000103";
    private static final String ALTAI = "00000000-0000-0000-0000-000000000101";
    private static final String MANAGER_EMAIL = "manager@tutandtam.ru";
    private static final String MANAGER_PASSWORD = "manager123";

    @Autowired
    private MockMvc mvc;

    private String managerToken() throws Exception {
        String body = mvc.perform(post("/api/auth/manager/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + MANAGER_EMAIL + "\",\"password\":\"" + MANAGER_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String touristJson(String fio, String phone, String birthdate, String email, String tgUsername) {
        String emailPart = email == null ? "null" : "\"" + email + "\"";
        String tgPart = tgUsername == null ? "null" : "\"" + tgUsername + "\"";
        return "{\"fio\":\"" + fio + "\",\"phone\":\"" + phone + "\",\"birthdate\":\"" + birthdate
                + "\",\"medicalType\":1,\"email\":" + emailPart + ",\"tgUsername\":" + tgPart + "}";
    }

    private String createContract(int tourists, String username, String touristsJson) throws Exception {
        String body = createContractRaw(tourists, touristsJson, 201);
        return JsonPath.read(body, "$.id");
    }

    private String createContractRaw(int tourists, String touristsJson, int expectedStatus) throws Exception {
        return createContractRaw(DAGESTAN, tourists, touristsJson, expectedStatus);
    }

    private String createContractRaw(String tourId, int tourists, String touristsJson, int expectedStatus)
            throws Exception {
        var request = post("/api/public/contracts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tourId\":\"" + tourId + "\",\"touristsCount\":" + tourists
                        + ",\"tourists\":" + touristsJson + "}");
        if (expectedStatus == 201) {
            return mvc.perform(request).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        }
        return mvc.perform(request).andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void publicCatalogShowsFreeSeatsWithoutAuthentication() throws Exception {
        mvc.perform(get("/api/public/tours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].freeSeats").isNumber());
        mvc.perform(get("/api/public/tours/" + DAGESTAN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Дагестан: дорога орлов"))
                .andExpect(jsonPath("$.price").value(62000))
                .andExpect(jsonPath("$.program").isArray());
    }

    @Test
    void contractPriceAndNumberAreCalculatedOnServer() throws Exception {
        String tourists = "[" + touristJson("Иванов Иван Иванович", "+7 (912) 345-67-89", "1990-01-01",
                "ivan@example.com", "ivan_petrov") + ","
                + touristJson("Петрова Анна Сергеевна", "89123456780", "1992-05-10", null, null) + "]";
        String body = mvc.perform(post("/api/public/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tourId\":\"" + DAGESTAN + "\",\"touristsCount\":2,\"tourists\":" + tourists + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contractNumber").isNotEmpty())
                .andExpect(jsonPath("$.touristsCount").value(2))
                .andExpect(jsonPath("$.totalPrice").value(124000))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.tourists[0].fullName").value("Иванов Иван Иванович"))
                .andReturn().getResponse().getContentAsString();
        String number = JsonPath.read(body, "$.contractNumber");
        assertThat(number).matches("^TT-\\d{4}-[A-HJ-NP-Z2-9]{6}$");
    }

    @Test
    void contractValidationRejectsBadCountsAndNamesAndPhones() throws Exception {
        String adult = touristJson("Иванов Иван", "79123456789", "1990-01-01", null, "ivan_petrov");
        createContractRaw(2, "[" + adult + "]", 400);
        createContractRaw(1, "[" + touristJson("Иван 123", "79123456789", "1990-01-01", null, "ivan_petrov") + "]", 400);
        createContractRaw(1, "[" + touristJson("Иванов Иван", "12345", "1990-01-01", null, "ivan_petrov") + "]", 400);
        createContractRaw(99, "[" + adult + "]", 400);
    }

    @Test
    void contractRejectsChildOnlyAndAcceptsChildWithAdult() throws Exception {
        String childOnly = "[" + touristJson("Ребёнок Малой", "79123456789", "2015-01-01", null, "parent_user") + "]";
        String rejected = createContractRaw(1, childOnly, 400);
        assertThat(rejected).contains("совершеннолетн");
        String childAndAdult = "[" + touristJson("Ребёнок Малой", "79123456780", "2015-01-01", null, null) + ","
                + touristJson("Взрослый Иван", "79123456781", "1988-02-02", null, "parent_user") + "]";
        createContractRaw(ALTAI, 2, childAndAdult, 201);
    }

    @Test
    void contractRejectsNoUsernameAndAcceptsUsernameOnOneTourist() throws Exception {
        String noUsername = "[" + touristJson("Иванов Иван", "79123456789", "1990-01-01", null, null) + "]";
        String rejected = createContractRaw(1, noUsername, 400);
        assertThat(rejected).contains("Telegram username");
        String oneOfSeveral = "[" + touristJson("Иванов Иван", "79123456782", "1990-01-01", null, null) + ","
                + touristJson("Петрова Анна", "79123456783", "1992-03-03", null, "anna_petrova") + "]";
        createContractRaw(ALTAI, 2, oneOfSeveral, 201);
    }

    @Test
    void paymentMovesContractToPaidAndIsIdempotent() throws Exception {
        String id = createContract(1, "ivan_petrov",
                "[" + touristJson("Сидоров Пётр Ильич", "79123456789", "1990-01-01", null, "ivan_petrov") + "]");
        mvc.perform(post("/api/public/contracts/" + id + "/pay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());
        mvc.perform(post("/api/public/contracts/" + id + "/pay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/public/contracts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void uniqueNumbersAndManagerCanChangeStatus() throws Exception {
        String first = createContract(1, "ivan_petrov",
                "[" + touristJson("Орлов Олег Олегович", "79123456784", "1990-01-01", null, "ivan_petrov") + "]");
        String second = createContract(1, "maria_zaitseva",
                "[" + touristJson("Зайцева Мария Игоревна", "79123456785", "1990-01-01", null, "maria_zaitseva") + "]");
        String firstNumber = JsonPath.read(mvc.perform(get("/api/public/contracts/" + first))
                .andReturn().getResponse().getContentAsString(), "$.contractNumber");
        String secondNumber = JsonPath.read(mvc.perform(get("/api/public/contracts/" + second))
                .andReturn().getResponse().getContentAsString(), "$.contractNumber");
        assertThat(firstNumber).isNotEqualTo(secondNumber);

        mvc.perform(get("/api/manager/contracts").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].contractNumber").exists());
        mvc.perform(patch("/api/manager/contracts/" + first + "/status")
                        .header("Authorization", "Bearer " + managerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.statusLabel").value("Отменён"));
    }

    @Test
    void purchaseCreatesMembersAndTelegramStartDeliversPendingNumber() throws Exception {
        String username = "chain_buyer";
        String body = mvc.perform(post("/api/public/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tourId\":\"" + DAGESTAN + "\",\"touristsCount\":2,\"tourists\":["
                                + touristJson("Иванов Иван Иванович", "79123456786", "1990-01-01",
                                "chain@example.com", "@" + username) + ","
                                + touristJson("Петрова Анна Сергеевна", "79123456787", "1992-02-02", null, null)
                                + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contractNumber").isNotEmpty())
                .andExpect(jsonPath("$.customerTgUsername").value(username))
                .andExpect(jsonPath("$.customerEmail").value("chain@example.com"))
                .andReturn().getResponse().getContentAsString();
        String number = JsonPath.read(body, "$.contractNumber");

        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"  " + number.toLowerCase() + "  \",\"tgId\":777001}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.members[0].fio").exists());

        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + number + "\",\"tgId\":777001,\"username\":\"@"
                                + username.toUpperCase() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.matchedTouristId").isNotEmpty())
                .andExpect(jsonPath("$.matchedFio").value("Иванов Иван Иванович"));

        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"TT-2099-XK7PQR\",\"tgId\":777001}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(false))
                .andExpect(jsonPath("$.members").isEmpty());

        String startBody = mvc.perform(post("/api/auth/tourist/telegram/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tgId\":777001,\"username\":\"@" + username.toUpperCase() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linked").value(true))
                .andExpect(jsonPath("$.pending.length()").value(1))
                .andExpect(jsonPath("$.pending[0].text").value(org.hamcrest.Matchers.containsString(number)))
                .andReturn().getResponse().getContentAsString();
        String notificationId = JsonPath.read(startBody, "$.pending[0].id");

        mvc.perform(post("/api/auth/tourist/telegram/delivered")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tgId\":777001,\"notificationIds\":[\"" + notificationId + "\"]}"))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/tourist/telegram/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tgId\":777001,\"username\":\"@" + username + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linked").value(true))
                .andExpect(jsonPath("$.pending").isEmpty());
    }

    @Test
    void managerCreatesContractForExistingTouristAndNumberAuthenticatesInBot() throws Exception {
        String token = managerToken();
        String touristBody = mvc.perform(post("/api/manager/tourists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"Менеджеров Иван Петрович\",\"birthdate\":\"1991-04-05T00:00:00Z\","
                                + "\"phoneNumber\":\"79990001122\",\"email\":\"manager.contract@example.com\","
                                + "\"medicalType\":0,\"tgUsername\":\"manager_contract_user\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String touristId = JsonPath.read(touristBody, "$.id");

        String contractBody = mvc.perform(post("/api/manager/contracts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"touristId\":\"" + touristId + "\",\"tourId\":\"" + DAGESTAN + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contractNumber").isNotEmpty())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.touristsCount").value(1))
                .andExpect(jsonPath("$.totalPrice").value(62000))
                .andExpect(jsonPath("$.tourists[0].fullName").value("Менеджеров Иван Петрович"))
                .andExpect(jsonPath("$.customerTgUsername").value("manager_contract_user"))
                .andReturn().getResponse().getContentAsString();
        String contractId = JsonPath.read(contractBody, "$.id");
        String number = JsonPath.read(contractBody, "$.contractNumber");
        assertThat(number).matches("^TT-\\d{4}-[A-HJ-NP-Z2-9]{6}$");

        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + number + "\",\"tgId\":777002,"
                                + "\"username\":\"@manager_contract_user\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.matchedTouristId").value(touristId))
                .andExpect(jsonPath("$.matchedFio").value("Менеджеров Иван Петрович"));

        mvc.perform(post("/api/manager/contracts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"touristId\":\"missing-tourist\",\"tourId\":\"" + DAGESTAN + "\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/manager/contracts/" + contractId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/manager/tourists/" + touristId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void contractCheckLimitsFailedAttemptsPerTelegramId() throws Exception {
        long tgId = 888001L;
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/tourist/contract-check")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"contractNumber\":\"TT-2099-NOPE" + i + "\",\"tgId\":" + tgId + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.found").value(false));
        }
        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"TT-2099-NOPE6\",\"tgId\":" + tgId + "}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void contractRejectsInvalidTelegramUsernameAndEmail() throws Exception {
        createContractRaw(1, "[" + touristJson("Иванов Иван Иванович", "79123456788", "1990-01-01",
                "bad", "ab") + "]", 400);
    }
}
