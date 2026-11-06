/*
 * Copyright (c) 2025 Original Author(s), PhonePe India Pvt. Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.phonepe.sentinelai.workflow.engine.http;

import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.github.tomakehurst.wiremock.matching.RequestPatternBuilder;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.models.node.HttpMethod;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;

import okhttp3.OkHttpClient;

import java.io.IOException;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.findAll;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HTTP contract tests using real OkHttp requests against a dynamically allocated local server.
 */
@WireMockTest
class HttpRequestExecutorTest {

    private final HttpRequestExecutor executor = new HttpRequestExecutor(new OkHttpClient());

    @Test
    void shouldExposeTransportFailureWithoutNetworkRetry() {
        final var client = new OkHttpClient.Builder().addInterceptor(chain -> {
            throw new IOException("connection failed");
        }).build();

        final var result = new HttpRequestExecutor(client).execute(
                                                                   HttpRequestSpec.builder().method(HttpMethod.GET).url(
                                                                                                                        "https://example.test/resource")
                                                                           .build());

        assertFalse(result.successful());
        assertEquals(0, result.statusCode());
        assertEquals("", result.body());
        assertTrue(result.errorMessage().contains("connection failed"));
    }

    @Test
    void shouldPreserveNonSuccessfulStatusAndBody(final WireMockRuntimeInfo server) {
        stubFor(any(urlEqualTo("/resource")).willReturn(aResponse().withStatus(503).withBody("unavailable")));

        final var result = executor.execute(HttpRequestSpec.builder().method(HttpMethod.GET)
                .url(server.getHttpBaseUrl() + "/resource").build());

        assertFalse(result.successful());
        assertEquals(503, result.statusCode());
        assertEquals("unavailable", result.body());
        assertEquals("HTTP 503", result.errorMessage());
    }

    @Test
    void shouldSendConfiguredMethodHeadersAndBody(final WireMockRuntimeInfo server) {
        stubFor(any(urlEqualTo("/resource")).willReturn(aResponse().withStatus(200).withBody("{\"ok\":true}")));
        for (final var method : HttpMethod.values()) {
            final var spec = HttpRequestSpec.builder().method(method).url(server.getHttpBaseUrl() + "/resource")
                    .headers(Map.of("X-Tenant", "tenant-1")).body("{\"name\":\"test\"}").build();

            final var result = executor.execute(spec);

            assertTrue(result.successful());
            assertEquals(200, result.statusCode());
            assertNull(result.errorMessage());
            final var expected = new RequestPatternBuilder(RequestMethod.fromString(method.name()),
                                                           urlEqualTo("/resource"))
                    .withHeader("X-Tenant", equalTo("tenant-1"));
            if (method.supportsBody()) {
                expected.withHeader("Content-Type", equalTo("application/json; charset=UTF-8"))
                        .withRequestBody(equalTo("{\"name\":\"test\"}"));
            }
            verify(1, expected);
            if (!method.supportsBody()) {
                assertEquals(0, findAll(expected).get(0).getBody().length);
            }
        }
    }

    @Test
    void shouldUseCustomContentTypeAndEmptyBodyWhenAbsent(final WireMockRuntimeInfo server) {
        stubFor(any(urlEqualTo("/resource")).willReturn(aResponse().withStatus(204)));

        final var result = executor.execute(HttpRequestSpec.builder().method(HttpMethod.POST)
                .url(server.getHttpBaseUrl() + "/resource").contentType("text/plain").build());

        assertTrue(result.successful());
        assertEquals("", result.body());
        final var expected = new RequestPatternBuilder(RequestMethod.POST, urlEqualTo("/resource"))
                .withHeader("Content-Type", equalTo("text/plain; charset=UTF-8"));
        verify(1, expected);
        assertEquals(0, findAll(expected).get(0).getBody().length);
    }
}
