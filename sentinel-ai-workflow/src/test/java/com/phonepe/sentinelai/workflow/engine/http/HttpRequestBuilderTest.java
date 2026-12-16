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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.node.HttpMethod;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HttpRequestBuilderTest {

    @Test
    void shouldDefaultContentTypeWithoutMutatingConfiguredSpec() {
        final var spec = HttpRequestSpec.builder().method(HttpMethod.POST).url("/items").body("{}")
                .headers(Map.of("X-Tenant", "one")).build();

        final var result = HttpRequestBuilder.fromHttpPluginConfig(HttpPluginConfig.builder().requestSpec(spec)
                .build());

        assertEquals("application/json", result.contentType());
        assertEquals(spec.headers(), result.headers());
        assertEquals(spec.body(), result.body());
        assertNull(spec.contentType());
    }

    @Test
    void shouldExpandToolPathAndBodyPlaceholders() {
        final var mapper = JsonUtils.createMapper();
        final var spec = HttpRequestSpec.builder().method(HttpMethod.POST).url("/items/{id}")
                .body("{\"count\":{{count}}}").contentType("application/custom+json").build();

        final var result = HttpRequestBuilder.fromHttpPluginConfigWithArgs(
                                                                           HttpPluginConfig.builder().requestSpec(spec)
                                                                                   .build(),
                                                                           mapper.createObjectNode().put("id", "item-1")
                                                                                   .put("count", 2),
                                                                           mapper);

        assertEquals("/items/item-1", result.url());
        assertEquals("{\"count\":2}", result.body());
        assertEquals("application/custom+json", result.contentType());
        assertEquals("/items/{id}", spec.url());
    }

    @Test
    void shouldOmitBodyForMethodsWithoutBodySupport() {
        for (final var method : List.of(HttpMethod.GET, HttpMethod.DELETE, HttpMethod.HEAD)) {
            final var mapper = JsonUtils.createMapper();
            final var config = HttpPluginConfig.builder().requestSpec(
                                                                      HttpRequestSpec.builder().method(method).url(
                                                                                                                   "/items/{id}")
                                                                              .body("ignored").build()).build();

            final var result = HttpRequestBuilder.fromHttpPluginConfigWithArgs(
                                                                               config,
                                                                               mapper.createObjectNode().put("id",
                                                                                                             "one"),
                                                                               mapper);

            assertEquals("/items/one", result.url());
            assertNull(result.body());
        }
    }

    @Test
    void shouldSerializeArgumentsWhenBodyTemplateIsAbsent() throws Exception {
        for (final var method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH)) {
            final var mapper = JsonUtils.createMapper();
            final var args = mapper.createObjectNode().put("text", "quoted \"value\"").put("active", true);
            final var config = HttpPluginConfig.builder().requestSpec(
                                                                      HttpRequestSpec.builder().method(method).url(
                                                                                                                   "/items")
                                                                              .build()).build();

            final var result = HttpRequestBuilder.fromHttpPluginConfigWithArgs(config, args, mapper);

            assertEquals(args, mapper.readTree(result.body()));
        }
    }
}
