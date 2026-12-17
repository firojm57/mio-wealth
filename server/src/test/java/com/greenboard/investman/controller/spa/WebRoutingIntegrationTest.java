package com.greenboard.investman.controller.spa;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebRoutingIntegrationTest extends ApiIntegrationTest {

    @ParameterizedTest
    @ValueSource(strings = {"/", "/debt", "/nope", "/a/b", "/savings", "/privacy", "/terms"})
    void appPathsForwardToIndexWithoutToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void apiWithoutTokenIs401Json() throws Exception {
        mockMvc.perform(get("/api/v1/investments"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"));
        mockMvc.perform(get("/api/v1/does-not-exist")).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownApiPathWithTokenIs404Json() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist").cookie(signUpAndLogin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/robots.txt", "/manifest.webmanifest", "/assets/missing.js", "/swagger-ui/index.html"})
    void filesWithExtensionAreNotForwardedAndNeedNoToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().is(not(401))).andExpect(forwardedUrl(null));
    }
}
