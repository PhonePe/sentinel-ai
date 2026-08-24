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

import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;

import java.util.Objects;
import java.util.Optional;

/**
 * Unified HTTP request executor used by both HttpNode and HttpTool. This eliminates code duplication and
 * ensures consistent HTTP behavior across the system.
 *
 * <p>Features:
 * <ul>
 * <li>Supports all standard HTTP methods (GET, POST, PUT, PATCH, DELETE, HEAD)</li>
 * <li>Handles headers and request bodies</li>
 * <li>Consistent error handling and logging</li>
 * <li>Thread-safe</li>
 * </ul>
 */
@Slf4j
@RequiredArgsConstructor
public class HttpRequestExecutor {

    private final OkHttpClient httpClient;

    /**
     * Execute an HTTP request and return the response.
     *
     * @param spec The HTTP request specification
     * @return The HTTP response
     */
    public HttpResponse execute(final HttpRequestSpec spec) {
        log.debug("Executing HTTP request: {} {}", spec.method(), spec.url());

        try {
            final var request = buildRequest(spec);

            try (final var response = httpClient.newCall(request).execute()) {
                final var responseBody = Optional.ofNullable(response.body())
                        .map(body -> {
                            try {
                                return body.string();
                            }
                            catch (final Exception e) {
                                log.warn("Failed to read response body", e);
                                return "";
                            }
                        })
                        .orElse("");

                final var httpResponse = HttpResponse.builder()
                        .statusCode(response.code())
                        .body(responseBody)
                        .successful(response.isSuccessful())
                        .errorMessage(response.isSuccessful() ? null : "HTTP " + response.code())
                        .build();

                if (response.isSuccessful()) {
                    log.debug("HTTP request successful: {} {}, status: {}",
                              spec.method(),
                              spec.url(),
                              response.code());
                }
                else {
                    log.debug("HTTP request failed: {} {}, status: {}, body: {}",
                              spec.method(),
                              spec.url(),
                              response.code(),
                              responseBody);
                }

                return httpResponse;
            }

        }
        catch (final Exception e) {
            log.error("HTTP request execution error: {} {}", spec.method(), spec.url(), e);
            return HttpResponse.builder()
                    .statusCode(0)
                    .body("")
                    .successful(false)
                    .errorMessage("HTTP request failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Build OkHttp Request from specification.
     */
    private Request buildRequest(final HttpRequestSpec spec) {
        final var requestBuilder = new Request.Builder().url(spec.url());

        Optional.ofNullable(spec.headers())
                .ifPresent(headers -> headers.forEach(requestBuilder::addHeader));

        if (spec.supportsBody()) {
            final var bodyContent = Objects.requireNonNullElse(spec.body(), "");
            final var contentType = Objects.requireNonNullElse(
                                                               spec.contentType(),
                                                               "application/json");
            final var requestBody = RequestBody.create(bodyContent, MediaType.parse(contentType));
            requestBuilder.method(spec.method().name(), requestBody);
        }
        else {
            requestBuilder.method(spec.method().name(), null);
        }

        return requestBuilder.build();
    }
}
