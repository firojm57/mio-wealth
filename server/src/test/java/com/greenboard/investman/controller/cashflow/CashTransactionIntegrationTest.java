package com.greenboard.investman.controller.cashflow;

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

/** Editing and deleting cash-flow entries against the real tenant schema, and what the summary shows after. */
class CashTransactionIntegrationTest extends ApiIntegrationTest {

    private static final String TRANSACTIONS = "/api/v1/cash-flow/transactions";
    private static final String DECEMBER = "/api/v1/cash-flow/summary?year=2026&month=12";

    @Test
    void editingAnEntryChangesTheSummaryAndDeletingRemovesIt() throws Exception {
        String token = signUpAndLogin();
        save(token, post(TRANSACTIONS), "INCOME", "SALARY", "80000", "2026-12-01", "").andExpect(status().isCreated());
        String id = idOf(save(token, post(TRANSACTIONS), "EXPENSE", "FOOD_DINING", "4000", "2026-12-05", "")
                .andExpect(status().isCreated()));

        save(token, put(TRANSACTIONS + "/" + id), "EXPENSE", "SHOPPING", "20000", "2026-12-06", ",\"tags\":\"Goa trip\"")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags").doesNotExist())
                .andExpect(jsonPath("$.amount").value(20000))
                .andExpect(jsonPath("$.transactionDate").value("2026-12-06"));
        mockMvc.perform(get(TRANSACTIONS + "/" + id).header("Authorization", token))
                .andExpect(jsonPath("$.categoryCode").value("SHOPPING"));
        mockMvc.perform(get(DECEMBER).header("Authorization", token))
                .andExpect(jsonPath("$.totalExpense").value(20000))
                .andExpect(jsonPath("$.savingsRate").value(75.0))
                .andExpect(jsonPath("$.expenseByCategory.length()").value(1))
                .andExpect(jsonPath("$.expenseByCategory[0].code").value("SHOPPING"));

        mockMvc.perform(delete(TRANSACTIONS + "/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        mockMvc.perform(get(TRANSACTIONS + "/" + id).header("Authorization", token)).andExpect(status().isNotFound());
        mockMvc.perform(get(DECEMBER).header("Authorization", token))
                .andExpect(jsonPath("$.totalExpense").value(0))
                .andExpect(jsonPath("$.savingsRate").value(100.0))
                .andExpect(jsonPath("$.expenseByCategory.length()").value(0));
        mockMvc.perform(get(TRANSACTIONS).header("Authorization", token))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void transferDetailsAreEditedDroppedAndDeletedWithTheEntry() throws Exception {
        String token = signUpAndLogin();
        String details = """
                ,"transferDetail":{"source":"HDFC","destination":"Mom","transferKind":"FAMILY"},
                "taxProfile":{"taxHead":"EXEMPT","isTaxable":false}""";
        String id = idOf(save(token, post(TRANSACTIONS), "TRANSFER", "FAMILY_TRANSFER", "15000", "2026-12-02", details)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transferDetail.destination").value("Mom"))
                .andExpect(jsonPath("$.taxProfile.financialYear").value("2026-2027")));

        save(token, put(TRANSACTIONS + "/" + id), "TRANSFER", "FAMILY_TRANSFER", "15000", "2026-12-02",
                ",\"transferDetail\":{\"source\":\"SBI\",\"destination\":\"Mom\",\"transferKind\":\"FAMILY\"}")
                .andExpect(status().isOk());
        mockMvc.perform(get(TRANSACTIONS + "/" + id).header("Authorization", token))
                .andExpect(jsonPath("$.transferDetail.source").value("SBI"))
                .andExpect(jsonPath("$.taxProfile").doesNotExist());
        mockMvc.perform(get(DECEMBER).header("Authorization", token))
                .andExpect(jsonPath("$.totalTransfer").value(15000));

        mockMvc.perform(delete(TRANSACTIONS + "/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        mockMvc.perform(get(DECEMBER).header("Authorization", token))
                .andExpect(jsonPath("$.totalTransfer").value(0));
    }

    @Test
    void badEditsAndOtherPeoplesEntriesAreRefused() throws Exception {
        String owner = signUpAndLogin();
        String id = idOf(save(owner, post(TRANSACTIONS), "EXPENSE", "FOOD_DINING", "4000", "2026-12-05", "")
                .andExpect(status().isCreated()));

        save(owner, put(TRANSACTIONS + "/" + id), "EXPENSE", "SALARY", "4000", "2026-12-05", "")
                .andExpect(status().isBadRequest());
        save(owner, put(TRANSACTIONS + "/" + id), "EXPENSE", "FOOD_DINING", "-1", "2026-12-05", "")
                .andExpect(status().isBadRequest());
        save(owner, put(TRANSACTIONS + "/nope"), "EXPENSE", "FOOD_DINING", "4000", "2026-12-05", "")
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(TRANSACTIONS + "/nope").header("Authorization", owner)).andExpect(status().isNotFound());

        String stranger = signUpAndLogin();
        save(stranger, put(TRANSACTIONS + "/" + id), "EXPENSE", "FOOD_DINING", "1", "2026-12-05", "")
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(TRANSACTIONS + "/" + id).header("Authorization", stranger)).andExpect(status().isNotFound());
        mockMvc.perform(delete(TRANSACTIONS + "/" + id)).andExpect(status().isUnauthorized());

        mockMvc.perform(get(TRANSACTIONS + "/" + id).header("Authorization", owner))
                .andExpect(jsonPath("$.amount").value(4000))
                .andExpect(jsonPath("$.categoryCode").value("FOOD_DINING"));
    }

    @Test
    void searchMatchesTitleOrRemarksIgnoringCaseFiltersAndPages() throws Exception {
        String token = signUpAndLogin();
        String[][] entries = {{"EXPENSE", "FOOD_DINING", "Groceries", "weekly"}, {"EXPENSE", "SHOPPING", "Diwali lights", "festival"},
                {"INCOME", "SALARY", "Salary", "Diwali bonus included"}, {"EXPENSE", "TRAVEL", "Train", "Goa"}};
        for (int i = 0; i < entries.length; i++) {
            mockMvc.perform(post(TRANSACTIONS).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("""
                    {"transactionType":"%s","categoryCode":"%s","title":"%s","remarks":"%s","amount":100,"transactionDate":"2026-12-0%d"}
                    """.formatted(entries[i][0], entries[i][1], entries[i][2], entries[i][3], i + 1))).andExpect(status().isCreated());
        }
        mockMvc.perform(get(TRANSACTIONS + "?search=DIWALI").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Salary"))
                .andExpect(jsonPath("$.content[1].title").value("Diwali lights"));
        mockMvc.perform(get(TRANSACTIONS + "?search=diwali&type=EXPENSE").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get(TRANSACTIONS + "?search=  goa ").header("Authorization", token))
                .andExpect(jsonPath("$.content[0].title").value("Train"));
        mockMvc.perform(get(TRANSACTIONS + "?page=1&size=3").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Groceries"))
                .andExpect(jsonPath("$.last").value(true));
    }

    private ResultActions save(String token, MockHttpServletRequestBuilder request, String type, String category,
                               String amount, String date, String details) throws Exception {
        return mockMvc.perform(request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("""
                {"transactionType":"%s","title":"t","amount":%s,"transactionDate":"%s","categoryCode":"%s"%s}
                """.formatted(type, amount, date, category, details)));
    }

    private String idOf(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asString();
    }
}
