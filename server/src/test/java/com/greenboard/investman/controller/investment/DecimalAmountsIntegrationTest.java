package com.greenboard.investman.controller.investment;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Amounts are stored and summed as exact decimals: no float drift, fractional units, no overflow. */
class DecimalAmountsIntegrationTest extends ApiIntegrationTest {

    @Test
    void paiseAddUpExactly() throws Exception {
        String token = signUpAndLogin();
        investment(token, "0.10", "1");
        investment(token, "0.20", "1");

        mockMvc.perform(get("/api/v1/investments/summary").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"totalInvested\":0.30")));
    }

    @Test
    void fractionalQuantityRoundTrips() throws Exception {
        String token = signUpAndLogin();
        investment(token, "1234.50", "12.345");

        mockMvc.perform(get("/api/v1/investments").header("Authorization", token))
                .andExpect(jsonPath("$[0].quantity").value(12.345))
                .andExpect(jsonPath("$[0].unitPrice").value(100.0));
    }

    @Test
    void largeTotalsDoNotOverflow() throws Exception {
        String token = signUpAndLogin();
        investment(token, "9999999999999.99", "1");
        investment(token, "9999999999999.99", "1");

        mockMvc.perform(get("/api/v1/balance/summary").header("Authorization", token))
                .andExpect(content().string(containsString("\"totalAssets\":19999999999999.98")));
    }

    private void investment(String token, String price, String quantity) throws Exception {
        mockMvc.perform(post("/api/v1/investments").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"assetName":"a","categoryCode":"MUTUAL_FUNDS","buyingPrice":%s,"quantity":%s}
                        """.formatted(price, quantity)))
                .andExpect(status().is2xxSuccessful());
    }
}
