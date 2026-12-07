package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.acme.openapi.runtime.RateLimitInfo;
import org.junit.jupiter.api.Test;

class RateLimitInterceptorTest {

    @Test
    void shouldInterceptAndExtractInfo() {
        RateLimitInterceptor interceptor = RateLimitInterceptor.create();
        HttpResponse response =
                HttpResponse.of(
                        200,
                        Map.of(
                                "X-RateLimit-Limit",
                                List.of("100"),
                                "X-RateLimit-Remaining",
                                List.of("99"),
                                "X-RateLimit-Reset",
                                List.of("1700000000")),
                        null);

        interceptor.intercept(response);

        assertThat(interceptor.getLastRateLimitInfo()).isPresent();
        RateLimitInfo info = interceptor.getLastRateLimitInfo().get();
        assertThat(info.limit()).isPresent().contains(100);
        assertThat(info.remaining()).isPresent().contains(99);
    }

    @Test
    void shouldTriggerCallbackWhenExceeded() {
        java.util.concurrent.atomic.AtomicReference<RateLimitInfo> captured =
                new java.util.concurrent.atomic.AtomicReference<>();

        RateLimitInterceptor interceptor =
                RateLimitInterceptor.builder().onRateLimitExceeded(captured::set).build();

        HttpResponse response =
                HttpResponse.of(
                        200,
                        Map.of(
                                "X-RateLimit-Limit",
                                List.of("100"),
                                "X-RateLimit-Remaining",
                                List.of("0")),
                        null);

        interceptor.intercept(response);

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().isExceeded()).isTrue();
    }
}
