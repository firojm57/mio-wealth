package com.greenboard.investman.controller.user;

import com.greenboard.investman.security.JwtAuthenticationFilter;
import com.greenboard.investman.support.ApiIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Correcting the profile, downloading all data and deleting the account (data-rights). */
class AccountDataIntegrationTest extends ApiIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    private String signUp() throws Exception {
        String userId = "dr" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"Asha","lastName":"Rao","email":"%s@example.com","consent":true}
                """.formatted(userId, PASSWORD, userId))).andExpect(status().isCreated());
        return userId;
    }

    private Cookie signIn(String userId) throws Exception {
        return mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(userId, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie(JwtAuthenticationFilter.SESSION_COOKIE);
    }

    private void postJson(Cookie session, String path, String json) throws Exception {
        mockMvc.perform(post(path).cookie(session).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is2xxSuccessful());
    }

    private String schemaOf(String userId) {
        return jdbc.queryForObject("SELECT tenant_schema FROM public.user_login WHERE user_id = ?", String.class, userId);
    }

    @Test
    void correctingDetailsAlsoMovesTheResetAddress() throws Exception {
        String userId = signUp();
        Cookie session = signIn(userId);
        String email = userId + "@new.example.com";

        mockMvc.perform(put("/api/v1/users/profile").cookie(session).contentType(MediaType.APPLICATION_JSON).content("""
                {"firstName":"Asha","middleName":"K","lastName":"Iyer","email":"%s","mobile":"+91 98765 43210"}
                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Iyer"))
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(get("/api/v1/users/profile").cookie(session))
                .andExpect(jsonPath("$.middleName").value("K"))
                .andExpect(jsonPath("$.mobile").value("+91 98765 43210"));
        assertThat(jdbc.queryForObject("SELECT email FROM public.user_login WHERE user_id = ?", String.class, userId)).isEqualTo(email);
    }

    @Test
    void correctingDetailsKeepsTheRulesAndEmailsUnique() throws Exception {
        String other = signUp();
        Cookie session = signIn(signUp());
        String body = "{\"firstName\":\"Asha\",\"lastName\":\"Rao\",\"email\":\"%s\"}";

        mockMvc.perform(put("/api/v1/users/profile").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(other.toUpperCase() + "@EXAMPLE.COM")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That e-mail is already used by another account."));
        mockMvc.perform(put("/api/v1/users/profile").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Rao\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/users/profile").contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("x@example.com")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theDownloadHoldsEverythingOfTheUserAndNothingOfOthers() throws Exception {
        String userId = signUp();
        Cookie session = signIn(userId);
        String today = LocalDate.now().toString();
        for (int i = 1; i <= 3; i++) {
            postJson(session, "/api/v1/investments", "{\"assetName\":\"Fund %d\",\"categoryCode\":\"MUTUAL_FUNDS\",\"buyingPrice\":1000}".formatted(i));
        }
        for (int i = 1; i <= 10; i++) {
            postJson(session, "/api/v1/cash-flow/transactions", """
                    {"transactionType":"EXPENSE","title":"Groceries %d","amount":250,"transactionDate":"%s","categoryCode":"FOOD_DINING"}
                    """.formatted(i, today));
        }
        postJson(session, "/api/v1/savings", "{\"name\":\"PPF\",\"categoryCode\":\"PPF\",\"amount\":5000,\"savingDate\":\"%s\"}".formatted(today));
        postJson(session, "/api/v1/balance/liabilities", "{\"name\":\"Car\",\"categoryCode\":\"AUTO_LOAN\",\"amount\":100000,\"interestRate\":9}");
        Cookie someoneElse = signIn(signUp());
        postJson(someoneElse, "/api/v1/investments", "{\"assetName\":\"Not yours\",\"categoryCode\":\"STOCKS\",\"buyingPrice\":1}");

        String json = mockMvc.perform(get("/api/v1/users/me/export").cookie(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"mio-wealth-%s-%s.json\"".formatted(userId, LocalDate.now())))
                .andReturn().getResponse().getContentAsString();

        JsonNode export = objectMapper.readTree(json);
        assertThat(export.get("userId").asString()).isEqualTo(userId);
        assertThat(export.get("profile").get("email").asString()).isEqualTo(userId + "@example.com");
        assertThat(export.get("investments")).hasSize(3);
        assertThat(export.get("transactions")).hasSize(10);
        assertThat(export.get("savings")).hasSize(1);
        assertThat(export.get("debts")).hasSize(1);
        assertThat(export.get("categories").size()).isPositive();
        assertThat(json).doesNotContain("Not yours");
    }

    @Test
    void aWrongPasswordDeletesNothing() throws Exception {
        String userId = signUp();
        Cookie session = signIn(userId);

        mockMvc.perform(post("/api/v1/users/me/delete").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong-password\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("That password is wrong."));

        mockMvc.perform(get("/api/v1/users/profile").cookie(session)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.schemata WHERE schema_name = ?",
                Integer.class, schemaOf(userId))).isEqualTo(1);
    }

    @Test
    void deletingRemovesTheAccountForGoodAndFreesTheUserId() throws Exception {
        String userId = signUp();
        Cookie session = signIn(userId);
        String schema = schemaOf(userId);
        postJson(session, "/api/v1/investments", "{\"assetName\":\"Fund\",\"categoryCode\":\"MUTUAL_FUNDS\",\"buyingPrice\":1000}");

        mockMvc.perform(post("/api/v1/users/me/delete").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(JwtAuthenticationFilter.SESSION_COOKIE, 0));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.schemata WHERE schema_name = ?",
                Integer.class, schema)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM public.user_login WHERE user_id = ?", Integer.class, userId)).isZero();
        mockMvc.perform(get("/api/v1/investments").cookie(session)).andExpect(status().isUnauthorized());
        mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(userId, PASSWORD)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"New","lastName":"Person","email":"%s@example.com","consent":true}
                """.formatted(userId, PASSWORD, userId))).andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/investments").cookie(signIn(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
