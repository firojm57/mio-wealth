package com.greenboard.investman.controller.auth;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** With the production default ({@code API_DOCS_ENABLED} unset) the docs are not served, and the SPA does not answer for them. */
@TestPropertySource(properties = {"springdoc.api-docs.enabled=${API_DOCS_ENABLED:false}", "springdoc.swagger-ui.enabled=${API_DOCS_ENABLED:false}"})
class ApiDocsOffIntegrationTest extends ApiIntegrationTest {

    @Test
    void apiDocsAndSwaggerAre404() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }
}
