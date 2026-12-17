package com.greenboard.investman.controller;

import jakarta.servlet.http.Cookie;
import com.greenboard.investman.support.ApiIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pins the JSON the UI relies on: field names, date formats, numbers, how empty values are written and the
 * error shape. Written on Spring Boot 3.4 and must pass unchanged on later framework versions.
 */
class ApiContractIntegrationTest extends ApiIntegrationTest {

    private static final String DATE_TIME = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?";

    @Test
    void investmentAndPortfolioResponses() throws Exception {
        Cookie token = signUpAndLogin();
        String body = send(token, "/api/v1/investments", """
                {"assetName":"  Infosys ","categoryCode":"STOCKS","buyingPrice":15000.5,"quantity":10,"unitPrice":1500.05,
                 "investmentDate":"2026-01-15","unknownField":"ignored"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Infosys"))
                .andExpect(jsonPath("$.investmentDate").value("2026-01-15T00:00:00"))
                .andExpect(jsonPath("$.buyingPrice").value(15000.5))
                .andExpect(jsonPath("$.sold").value(false))
                .andExpect(jsonPath("$.sellingPrice").value(nullValue()))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(body, "$")).containsExactlyInAnyOrder("id", "name", "categoryCode", "categoryName", "quantity",
                "unitPrice", "buyingPrice", "percentChange", "investmentDate", "sold", "sellingPrice", "soldDate",
                "currentValue", "gain", "gainPercentage", "remarks");

        String list = getWith(token, "/api/v1/investments").andExpect(jsonPath("$[0].quantity").value(10))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(list, "$[0]")).isEqualTo(keys(body, "$"));

        String summary = getWith(token, "/api/v1/investments/summary")
                .andExpect(jsonPath("$.totalInvested").value(15000.5))
                .andExpect(jsonPath("$.activeHoldingsCount").value(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(summary, "$")).containsExactlyInAnyOrder("totalInvested", "currentPortfolioValue",
                "unrealizedProfitLoss", "unrealizedProfitLossPercentage", "realizedProfitLoss",
                "realizedProfitLossPercentage", "totalReturn", "totalReturnPercentage", "totalHoldingsCount",
                "activeHoldingsCount", "soldHoldingsCount");

        String assets = getWith(token, "/api/v1/balance/assets")
                .andExpect(jsonPath("$[0].date").value("2026-01-15T00:00:00"))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(assets, "$[0]")).containsExactlyInAnyOrder("id", "name", "symbol", "domain", "categoryCode",
                "categoryName", "amount", "quantity", "unitPrice", "date");

        String balance = getWith(token, "/api/v1/balance/summary")
                .andExpect(jsonPath("$.totalAssets").value(15000.5))
                .andExpect(jsonPath("$.assetsByCategory[0].code").value("STOCKS"))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(balance, "$")).containsExactlyInAnyOrder("totalAssets", "totalLiabilities", "netWorth",
                "equityRatio", "assetsByCategory");
        assertThat(keys(balance, "$.assetsByCategory[0]")).containsExactlyInAnyOrder("code", "name", "amount");
    }

    @Test
    void savingDebtAndCashFlowResponses() throws Exception {
        Cookie token = signUpAndLogin();
        String saving = send(token, "/api/v1/savings", """
                {"name":"PPF","categoryCode":"PPF","amount":50000,"interestRate":7.1,"savingDate":"2025-04-01"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.savingDate").value("2025-04-01"))
                .andExpect(jsonPath("$.maturityDate").value(nullValue()))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(saving, "$")).containsExactlyInAnyOrder("id", "name", "categoryCode", "categoryName", "amount",
                "interestRate", "savingDate", "maturityDate", "remarks");

        String debt = send(token, "/api/v1/balance/liabilities", """
                {"name":"Card","categoryCode":"CREDIT_CARD","amount":5000,"interestRate":36}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(DATE_TIME)))
                .andExpect(jsonPath("$.remarks").value(nullValue()))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(debt, "$")).containsExactlyInAnyOrder("id", "name", "domain", "categoryCode", "categoryName",
                "amount", "interestRate", "remarks", "createdAt");

        String entry = send(token, "/api/v1/cash-flow/transactions", """
                {"transactionType":"TRANSFER","title":"To mom","amount":5000,"transactionDate":"2026-12-01",
                 "categoryCode":"FAMILY_TRANSFER","transferDetail":{"transferKind":"FAMILY","destination":"Mom"}}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionDate").value("2026-12-01"))
                .andExpect(jsonPath("$.transferDetail.source").value(nullValue()))
                .andExpect(jsonPath("$.taxProfile").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(DATE_TIME)))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(entry, "$")).containsExactlyInAnyOrder("id", "transactionType", "title", "amount",
                "transactionDate", "categoryCode", "categoryName", "periodStart", "periodEnd", "remarks",
                "transferDetail", "taxProfile", "createdAt", "updatedAt");

        String page = getWith(token, "/api/v1/cash-flow/transactions?page=0&size=5")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(page, "$")).containsExactlyInAnyOrder("content", "pageNumber", "pageSize", "totalElements",
                "totalPages", "last");

        String cashSummary = getWith(token, "/api/v1/cash-flow/summary").andReturn().getResponse().getContentAsString();
        assertThat(keys(cashSummary, "$")).containsExactlyInAnyOrder("totalIncome", "totalExpense", "netCashFlow",
                "savingsRate", "totalTransfer", "expenseByCategory");
        getWith(token, "/api/v1/cash-flow/trends").andExpect(jsonPath("$[0].month").value(matchesPattern("\\d{4}-\\d{2}")));

        String profile = getWith(token, "/api/v1/users/profile")
                .andExpect(jsonPath("$.firstName").value("Test"))
                .andExpect(jsonPath("$.middleName").value(nullValue()))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(profile, "$")).containsExactlyInAnyOrder("firstName", "middleName", "lastName", "email",
                "mobile", "addressVOS");
        String categories = getWith(token, "/api/v1/categories?domain=SAVING").andReturn().getResponse().getContentAsString();
        assertThat(keys(categories, "$[0]")).containsExactlyInAnyOrder("code", "name", "domain", "description", "custom");
    }

    @ParameterizedTest
    @CsvSource({"2026-01-15, 2026-01-15T00:00:00", "2026-01-15T14:30:00, 2026-01-15T14:30:00",
            "2026-01-15T14:30:00.5, 2026-01-15T14:30:00.5", "2026-01-15T14:30:00+05:30, 2026-01-15T14:30:00"})
    void everyAcceptedInputDateFormatIsStoredTheSame(String sent, String stored) throws Exception {
        Cookie token = signUpAndLogin();
        send(token, "/api/v1/investments", """
                {"assetName":"Gold","categoryCode":"GOLD","buyingPrice":1000,"investmentDate":"%s"}""".formatted(sent))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.investmentDate").value(stored));
    }

    @Test
    void errorResponsesKeepTheirShape() throws Exception {
        Cookie token = signUpAndLogin();
        String invalid = send(token, "/api/v1/investments", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(matchesPattern(".*assetName: is required.*")))
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(invalid, "$")).containsExactlyInAnyOrder("timestamp", "status", "error", "message", "path",
                "requestId");

        String missing = getWith(token, "/api/v1/investments/nope").andReturn().getResponse().getContentAsString();
        assertThat(keys(missing, "$")).isEqualTo(keys(invalid, "$"));
        assertThat((Integer) JsonPath.read(missing, "$.status")).isEqualTo(404);

        String unauthorized = mockMvc.perform(get("/api/v1/investments"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(keys(unauthorized, "$")).containsExactlyInAnyOrder("status", "message", "requestId");

        send(token, "/api/v1/investments", "{\"assetName\":\"x\",\"categoryCode\":\"GOLD\",\"buyingPrice\":1,"
                + "\"investmentDate\":\"15/01/2026\"}").andExpect(status().isBadRequest());
    }

    @Test
    void signInAndTooManyAttemptsResponses() throws Exception {
        String id = "ct" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"A","lastName":"B","email":"%s@example.com","consent":true}""".formatted(id, PASSWORD, id)))
                .andExpect(status().isCreated());
        String login = "{\"userId\":\"%s\",\"password\":\"%s\"}";
        String ok = mockMvc.perform(auth("/api/v1/auth/login", login.formatted(id, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(keys(ok, "$")).containsExactlyInAnyOrder("userId", "userProfile"); // the token travels only in the session cookie

        String wrong = login.formatted(id, "wrong-password");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(auth("/api/v1/auth/login", wrong));
        }
        String limited = mockMvc.perform(auth("/api/v1/auth/login", wrong))
                .andExpect(status().isTooManyRequests()).andReturn().getResponse().getContentAsString();
        assertThat(keys(limited, "$")).containsExactlyInAnyOrder("timestamp", "status", "error", "message", "path",
                "requestId");
    }

    private ResultActions send(Cookie token, String path, String json) throws Exception {
        return mockMvc.perform(post(path).cookie(token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions getWith(Cookie token, String path) throws Exception {
        return mockMvc.perform(get(path).cookie(token));
    }

    private static java.util.Set<String> keys(String json, String path) {
        Map<String, Object> node = JsonPath.read(json, path);
        return node.keySet();
    }
}
