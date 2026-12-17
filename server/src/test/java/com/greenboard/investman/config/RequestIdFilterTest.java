package com.greenboard.investman.config;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @Test
    void keepsAWellFormedIncomingId() throws Exception {
        assertThat(run("support-case-0042")).isEqualTo("support-case-0042");
    }

    @Test
    void generatesAnIdWhenMissingOrMalformed() throws Exception {
        assertThat(run(null)).matches("[0-9a-f-]{36}");
        assertThat(run("bad id\nwith newline")).matches("[0-9a-f-]{36}");
        assertThat(run("short")).matches("[0-9a-f-]{36}");
    }

    /** Runs the filter and returns the ID seen in MDC during the request, checking the header matches and MDC is cleared. */
    private String run(String incoming) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (incoming != null) {
            request.addHeader(RequestIdFilter.HEADER, incoming);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seen = new AtomicReference<>();
        filter.doFilter(request, response, (req, res) -> seen.set(MDC.get(RequestIdFilter.MDC_KEY)));
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(seen.get());
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
        return seen.get();
    }
}
