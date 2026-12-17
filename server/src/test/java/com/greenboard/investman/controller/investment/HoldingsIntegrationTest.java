package com.greenboard.investman.controller.investment;

import com.greenboard.investman.service.cashflow.CashTransactionService;
import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Holdings JSON, the sell action and how held investments count in the balance. */
class HoldingsIntegrationTest extends ApiIntegrationTest {

    @MockitoSpyBean
    private CashTransactionService cashTransactionService;

    @Test
    void heldHoldingIsLeanAndValuedAtCurrentValue() throws Exception {
        String token = signUpAndLogin();
        create(token, "10000", "20");

        mockMvc.perform(get("/api/v1/investments").header("Authorization", token))
                .andExpect(jsonPath("$[0].sold").value(false))
                .andExpect(jsonPath("$[0].currentValue").value(12000))
                .andExpect(jsonPath("$[0].gain").value(2000))
                .andExpect(jsonPath("$[0].gainPercentage").value(20))
                .andExpect(jsonPath("$[0].isSold").doesNotExist())
                .andExpect(jsonPath("$[0].amount").doesNotExist())
                .andExpect(jsonPath("$[0].symbol").doesNotExist())
                .andExpect(jsonPath("$[0].domain").doesNotExist())
                .andExpect(jsonPath("$[0].allocationPercentage").doesNotExist());

        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalAssets").value(12000))
                .andExpect(jsonPath("$.netWorth").value(12000));
    }

    @Test
    void soldHoldingShowsRealizedGainLeavesAssetsAndCannotBeSoldTwice() throws Exception {
        String token = signUpAndLogin();
        String id = create(token, "10000", "0");

        sell(token, id, "9000")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sold").value(true))
                .andExpect(jsonPath("$.sellingPrice").value(9000))
                .andExpect(jsonPath("$.currentValue").doesNotExist())
                .andExpect(jsonPath("$.gain").value(-1000))
                .andExpect(jsonPath("$.gainPercentage").value(-10));
        sell(token, id, "12000").andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalAssets").value(0));
        mockMvc.perform(get("/api/v1/cash-flow/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalIncome").value(0));
    }

    @Test
    void saleIsUndoneWhenTheIncomeEntryFails() throws Exception {
        String token = signUpAndLogin();
        String id = create(token, "40000", "0");
        doThrow(new IllegalStateException("entry failed")).when(cashTransactionService).createTransaction(any());

        sell(token, id, "50000").andExpect(status().is5xxServerError());

        mockMvc.perform(get("/api/v1/investments/" + id).header("Authorization", token))
                .andExpect(jsonPath("$.sold").value(false));
    }

    private String create(String token, String price, String pct) throws Exception {
        String body = mockMvc.perform(post("/api/v1/investments").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"assetName":"a","categoryCode":"STOCKS","buyingPrice":%s,"percentChange":%s}
                        """.formatted(price, pct)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asString();
    }

    private org.springframework.test.web.servlet.ResultActions sell(String token, String id, String price) throws Exception {
        return mockMvc.perform(patch("/api/v1/investments/" + id + "/sold").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"sellingPrice\":%s}".formatted(price)));
    }
}
