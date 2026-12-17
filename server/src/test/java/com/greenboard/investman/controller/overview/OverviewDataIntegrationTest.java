package com.greenboard.investman.controller.overview;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The figures the Overview reads: category groups in the cash-flow and balance summaries. */
class OverviewDataIntegrationTest extends ApiIntegrationTest {

    @Test
    void monthSummaryGroupsExpensesByCategoryLargestFirst() throws Exception {
        String token = signUpAndLogin();
        entry(token, "INCOME", "SALARY", "80000", "2026-12-01");
        entry(token, "EXPENSE", "TRANSPORTATION", "4000", "2026-12-05");
        entry(token, "EXPENSE", "FOOD_DINING", "2500", "2026-12-06");
        entry(token, "EXPENSE", "FOOD_DINING", "3500", "2026-12-07");
        entry(token, "EXPENSE", "SHOPPING", "9999", "2026-11-30");

        mockMvc.perform(get("/api/v1/cash-flow/summary?year=2026&month=12").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalExpense").value(10000))
                .andExpect(jsonPath("$.savingsRate").value(87.5))
                .andExpect(jsonPath("$.totalTransfer").value(0))
                .andExpect(jsonPath("$.expenseByCategory.length()").value(2))
                .andExpect(jsonPath("$.expenseByCategory[0].code").value("FOOD_DINING"))
                .andExpect(jsonPath("$.expenseByCategory[0].amount").value(6000))
                .andExpect(jsonPath("$.expenseByCategory[1].code").value("TRANSPORTATION"));

        mockMvc.perform(get("/api/v1/cash-flow/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalExpense").value(19999))
                .andExpect(jsonPath("$.expenseByCategory[0].code").value("SHOPPING"));
    }

    @Test
    void balanceSummaryGroupsAssetsByCategory() throws Exception {
        String token = signUpAndLogin();
        investment(token, "MUTUAL_FUNDS", 50000);
        investment(token, "MUTUAL_FUNDS", 25000);
        investment(token, "STOCKS", 25000);

        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssets").value(100000.0))
                .andExpect(jsonPath("$.assetsByCategory.length()").value(2))
                .andExpect(jsonPath("$.assetsByCategory[0].code").value("MUTUAL_FUNDS"))
                .andExpect(jsonPath("$.assetsByCategory[0].amount").value(75000.0))
                .andExpect(jsonPath("$.assetsByCategory[1].code").value("STOCKS"));
    }

    @Test
    void newUserHasEmptyGroups() throws Exception {
        String token = signUpAndLogin();
        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(jsonPath("$.netWorth").value(0.0))
                .andExpect(jsonPath("$.assetsByCategory.length()").value(0));
        mockMvc.perform(get("/api/v1/cash-flow/summary?year=2026&month=12").header("Authorization", token))
                .andExpect(jsonPath("$.expenseByCategory.length()").value(0));
    }

    private void entry(String token, String type, String category, String amount, String date) throws Exception {
        mockMvc.perform(post("/api/v1/cash-flow/transactions").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"transactionType":"%s","title":"t","amount":%s,"transactionDate":"%s","categoryCode":"%s"}
                        """.formatted(type, amount, date, category)))
                .andExpect(status().isCreated());
    }

    private void investment(String token, String category, double price) throws Exception {
        mockMvc.perform(post("/api/v1/investments").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"assetName":"a","categoryCode":"%s","buyingPrice":%s,"quantity":1,"unitPrice":%s}
                        """.formatted(category, price, price)))
                .andExpect(status().is2xxSuccessful());
    }
}
