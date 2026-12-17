package com.greenboard.investman.controller.saving;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SavingIntegrationTest extends ApiIntegrationTest {

    private static final String TODAY = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();

    @Test
    void addUpdateAndDeleteASaving() throws Exception {
        String token = signUpAndLogin();
        String body = save(token, post("/api/v1/savings"), "SBI PPF", "PPF", "450000", TODAY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("SBI PPF"))
                .andExpect(jsonPath("$.savingDate").value(TODAY))
                .andExpect(jsonPath("$.accountNumber").doesNotExist())
                .andExpect(jsonPath("$.tags").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(body).get("id").asString();

        save(token, put("/api/v1/savings/" + id), "SBI PPF", "PPF", "500000", TODAY).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/savings").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].amount").value(500000));
        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalAssets").value(500000))
                .andExpect(jsonPath("$.assetsByCategory[0].code").value("PPF"));

        mockMvc.perform(delete("/api/v1/savings/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalAssets").value(0));
    }

    @Test
    void netWorthCountsSavings() throws Exception {
        String token = signUpAndLogin();
        mockMvc.perform(post("/api/v1/investments").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"assetName\":\"a\",\"categoryCode\":\"STOCKS\",\"buyingPrice\":200000}")).andExpect(status().isCreated());
        save(token, post("/api/v1/savings"), "FD", "FD", "300000", TODAY).andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/balance/liabilities").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Car\",\"categoryCode\":\"AUTO_LOAN\",\"amount\":100000,\"interestRate\":9}"))
                .andExpect(status().is2xxSuccessful());

        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.netWorth").value(400000));
    }

    @Test
    void badInputIsRejected() throws Exception {
        String token = signUpAndLogin();
        save(token, post("/api/v1/savings"), "x", "STOCKS", "1000", TODAY).andExpect(status().isBadRequest());
        save(token, post("/api/v1/savings"), "", "PPF", "1000", TODAY).andExpect(status().isBadRequest());
        save(token, post("/api/v1/savings"), "x", "PPF", "-1", TODAY).andExpect(status().isBadRequest());
        save(token, post("/api/v1/savings"), "x", "PPF", "1000", LocalDate.parse(TODAY).plusDays(1).toString())
                .andExpect(status().isBadRequest());
        save(token, put("/api/v1/savings/nope"), "x", "PPF", "1000", TODAY).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/savings").header("Authorization", token)).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/savings")).andExpect(status().isUnauthorized());
    }

    private ResultActions save(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String name, String category, String amount, String date) throws Exception {
        return mockMvc.perform(request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"%s","categoryCode":"%s","amount":%s,"interestRate":7.1,"savingDate":"%s","accountNumber":"123456"}
                """.formatted(name, category, amount, date)));
    }
}
