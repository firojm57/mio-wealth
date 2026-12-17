package com.greenboard.investman.controller.balance;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DebtIntegrationTest extends ApiIntegrationTest {

    private static final String DEBTS = "/api/v1/balance/liabilities";

    @Test
    void theOldCombinedBalanceEndpointIsGone() throws Exception {
        String token = signUpAndLogin();
        mockMvc.perform(get("/api/v1/balance").header("Authorization", token)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/balance/assets").header("Authorization", token)).andExpect(status().isOk());
    }

    @Test
    void addEditAndDeleteADebt() throws Exception {
        String token = signUpAndLogin();
        String body = debt(token, post(DEBTS), "HDFC Home Loan", "HOME_LOAN", "3500000", "8.5")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.remarks").value("EMI on the 5th"))
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(body).get("id").asString();
        debt(token, post(DEBTS), "Card", "CREDIT_CARD", "50000", "36").andExpect(status().isCreated());

        debt(token, put(DEBTS + "/" + id), "HDFC Home Loan", "HOME_LOAN", "3420000", "8.5")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(3420000));
        mockMvc.perform(get(DEBTS + "/" + id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryCode").value("HOME_LOAN"));
        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalLiabilities").value(3470000))
                .andExpect(jsonPath("$.netWorth").value(-3470000));

        mockMvc.perform(delete(DEBTS + "/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        mockMvc.perform(get(DEBTS).header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Card"));
    }

    @Test
    void badInputIsRejected() throws Exception {
        String token = signUpAndLogin();
        debt(token, post(DEBTS), "x", "SALARY", "1000", "5").andExpect(status().isBadRequest());
        debt(token, post(DEBTS), "x", "HOME_LOAN", "0", "5").andExpect(status().isBadRequest());
        debt(token, post(DEBTS), "x", "HOME_LOAN", "1000", "101")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("interestRate")));
        debt(token, put(DEBTS + "/nope"), "x", "HOME_LOAN", "1000", "5").andExpect(status().isNotFound());
        mockMvc.perform(get(DEBTS + "/nope").header("Authorization", token)).andExpect(status().isNotFound());
        mockMvc.perform(delete(DEBTS + "/nope").header("Authorization", token)).andExpect(status().isNotFound());
        mockMvc.perform(get(DEBTS).header("Authorization", token)).andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions debt(String token, MockHttpServletRequestBuilder request, String name, String category,
                               String amount, String rate) throws Exception {
        return mockMvc.perform(request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"%s","categoryCode":"%s","amount":%s,"interestRate":%s,"remarks":"EMI on the 5th"}
                """.formatted(name, category, amount, rate)));
    }
}
