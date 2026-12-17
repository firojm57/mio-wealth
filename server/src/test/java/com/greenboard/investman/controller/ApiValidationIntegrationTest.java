package com.greenboard.investman.controller;

import com.greenboard.investman.service.category.CategoryService;
import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** One request per rule: every bad input gets a 400/404/409 with a plain message naming the field. */
@ExtendWith(OutputCaptureExtension.class)
class ApiValidationIntegrationTest extends ApiIntegrationTest {

    private static final String INVESTMENTS = "/api/v1/investments";
    private static final String CASH = "/api/v1/cash-flow/transactions";
    private static final String DEBTS = "/api/v1/balance/liabilities";

    @MockitoSpyBean
    private CategoryService categoryService;

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = signUpAndLogin();
    }

    @Test
    void unreadableRequestsSayWhatIsWrong() throws Exception {
        send(post(CASH), "{\"title\": ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is not valid JSON"));
        send(post(CASH), cash("GIFT", "Gift", "100", "2025-01-10", "SALARY")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request has an invalid value for transactionType"));
        mockMvc.perform(get(CASH + "?type=GIFT").header("Authorization", token)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request has an invalid value for type"));
    }

    @Test
    void unexpectedErrorsHideTheirDetailsAndCarryTheRequestId(CapturedOutput log) throws Exception {
        doThrow(new IllegalStateException("db password is hunter2")).when(categoryService).getCategoriesByDomain(any());
        mockMvc.perform(get("/api/v1/categories").header("Authorization", token).header("X-Request-Id", "support-case-0042"))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string("X-Request-Id", "support-case-0042"))
                .andExpect(jsonPath("$.requestId").value("support-case-0042"))
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."))
                .andExpect(content().string(not(containsString("IllegalState"))))
                .andExpect(content().string(not(containsString("hunter2"))));
        org.assertj.core.api.Assertions.assertThat(log.getOut())
                .containsPattern("\\[support-case-0042\\] : Unexpected error on GET /api/v1/categories");
    }

    @Test
    void unknownRecordsAre404() throws Exception {
        for (String path : new String[]{INVESTMENTS + "/nope", CASH + "/nope"}) {
            mockMvc.perform(get(path).header("Authorization", token)).andExpect(status().isNotFound());
            mockMvc.perform(delete(path).header("Authorization", token)).andExpect(status().isNotFound());
        }
        send(put(INVESTMENTS + "/nope"), investment("Gold", "1000", "2025-01-10")).andExpect(status().isNotFound());
        send(put(CASH + "/nope"), cash("INCOME", "Pay", "100", "2025-01-10", "SALARY")).andExpect(status().isNotFound());
    }

    @Test
    void investmentLimits() throws Exception {
        rejected(post(INVESTMENTS), investment("Gold", "-1", "2025-01-10"), "buyingPrice: must be more than 0");
        rejected(post(INVESTMENTS), investment("Gold", "12345678901234", "2025-01-10"), "buyingPrice: must have at most 13 digits");
        rejected(post(INVESTMENTS), investment("Gold", "1000", "2999-01-10"), "investmentDate: must not be in the future");
        rejected(post(INVESTMENTS), investment("Gold", "1000", "2025-01-10").replace("}", ",\"quantity\":0}"), "quantity: must be more than 0");
        rejected(post(INVESTMENTS), investment("Gold", "1000", "2025-01-10").replace("}", ",\"unitPrice\":-5}"), "unitPrice: must be more than 0");
        rejected(post(INVESTMENTS), investment("Gold", "1000", "2025-01-10").replace("}", ",\"percentChange\":100001}"), "percentChange: must be at most 100000");
        rejected(post(INVESTMENTS), investment("x".repeat(151), "1000", "2025-01-10"), "assetName: must be at most 150 characters");
        rejected(post(INVESTMENTS), investment("Gold", "1000", "2025-01-10").replace("GOLD", "SALARY"), "categoryCode is not a valid investment category");

        String id = objectMapper.readTree(send(post(INVESTMENTS), investment("Gold", "1000", "2025-06-01"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asString();
        rejected(patch(INVESTMENTS + "/" + id + "/sold"), "{\"sellingPrice\":1200,\"soldDate\":\"2025-01-01T00:00:00\"}",
                "soldDate must not be before the investment date");
        rejected(patch(INVESTMENTS + "/" + id + "/sold"), "{\"sellingPrice\":-1}", "sellingPrice: must be 0 or more");
        rejected(patch(INVESTMENTS + "/" + id + "/percentage"), "{\"percentChange\":-101}", "percentChange: must be at least -100");
    }

    @Test
    void cashEntryLimits() throws Exception {
        rejected(post(CASH), cash("INCOME", "Pay", "0", "2025-01-10", "SALARY"), "amount: must be more than 0");
        rejected(post(CASH), cash("INCOME", "Pay", "100", "2999-01-10", "SALARY"), "transactionDate: must not be in the future");
        rejected(post(CASH), cash("INCOME", "x".repeat(151), "100", "2025-01-10", "SALARY"), "title: must be at most 150 characters");
        rejected(post(CASH), cash("INCOME", "Pay", "100", "2025-01-10", "HOUSING"), "categoryCode is not a valid income category");
        rejected(post(CASH), cash("TRANSFER", "Move", "100", "2025-01-10", "FAMILY_TRANSFER").replace("}", ",\"transferDetail\":{\"source\":\"A\"}}"),
                "transferDetail.transferKind: is required");
    }

    @Test
    void textIsTrimmedAndBlankIsRequired() throws Exception {
        send(post(DEBTS), debt("   ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("name: is required"));
        send(post(DEBTS), debt("  Gold loan ")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Gold loan"));
    }

    @Test
    void duplicateCategoryIs409AndPageSizeIsCapped() throws Exception {
        send(post("/api/v1/categories"), "{\"code\":\"STOCKS\",\"name\":\"Stocks\",\"domain\":\"INVESTMENT\"}")
                .andExpect(status().isConflict());
        mockMvc.perform(get(CASH + "?size=100000").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(100));
    }

    private void rejected(MockHttpServletRequestBuilder request, String body, String message) throws Exception {
        send(request, body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString(message)));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String investment(String name, String price, String date) {
        return "{\"assetName\":\"%s\",\"categoryCode\":\"GOLD\",\"buyingPrice\":%s,\"investmentDate\":\"%sT00:00:00\"}"
                .formatted(name, price, date);
    }

    private static String cash(String type, String title, String amount, String date, String category) {
        return "{\"transactionType\":\"%s\",\"title\":\"%s\",\"amount\":%s,\"transactionDate\":\"%s\",\"categoryCode\":\"%s\"}"
                .formatted(type, title, amount, date, category);
    }

    private static String debt(String name) {
        return "{\"name\":\"%s\",\"categoryCode\":\"HOME_LOAN\",\"amount\":100000,\"interestRate\":9}".formatted(name);
    }
}
