package com.greenboard.investman.controller.auth;

import com.greenboard.investman.security.JwtAuthenticationFilter;
import com.greenboard.investman.support.ApiIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SessionCookieIntegrationTest extends ApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Test
    void signInSetsAnHttpOnlyStrictCookieScopedToTheApi() throws Exception {
        String id = "sc" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"A","lastName":"B","email":"%s@example.com","consent":true}""".formatted(id, PASSWORD, id)))
                .andExpect(status().isCreated());
        mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(id, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(containsString("mio_session="),
                        containsString("Path=/api"), containsString("Max-Age=86400"), containsString("HttpOnly"),
                        containsString("SameSite=Strict"),
                        not(containsString("Secure"))))) // the local profile runs on plain HTTP; every other profile is Secure
                .andExpect(cookie().httpOnly(JwtAuthenticationFilter.SESSION_COOKIE, true));
    }

    @Test
    void theCookieIsTheOnlyCredential() throws Exception {
        Cookie session = signUpAndLogin();
        mockMvc.perform(get("/api/v1/investments").cookie(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/investments").header("Authorization", "Bearer " + session.getValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signOutClearsTheCookieWithOrWithoutASession() throws Exception {
        Cookie session = signUpAndLogin();
        mockMvc.perform(post("/api/v1/auth/logout").cookie(session))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(JwtAuthenticationFilter.SESSION_COOKIE, 0))
                .andExpect(cookie().path(JwtAuthenticationFilter.SESSION_COOKIE, "/api"));
        mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie(JwtAuthenticationFilter.SESSION_COOKIE, "expired.or.bad")))
                .andExpect(status().isNoContent());
    }

    @Test
    void changesWithoutTheCsrfTokenAre403() throws Exception {
        MockMvc plain = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Cookie session = signUpAndLogin();
        String body = "{\"assetName\":\"Gold coin\",\"categoryCode\":\"GOLD\",\"buyingPrice\":1000,\"investmentDate\":\"2026-01-15\"}";

        plain.perform(post("/api/v1/investments").cookie(session).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        plain.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        // A fresh browser gets the token from its first request (the start-up "who is signed in?"), then sends it back.
        Cookie xsrf = plain.perform(get("/api/v1/users/profile")).andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        assertThat(xsrf.isHttpOnly()).isFalse();
        plain.perform(post("/api/v1/investments").cookie(session, xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }
}
