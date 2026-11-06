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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.client.HttpConfiguration;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultUrlResolverTest {

    private final DefaultUrlResolver resolver = new DefaultUrlResolver();

    @Test
    void shouldCombineHostPortAndRelativePath() {
        final var config = HttpPluginConfig.builder()
                .httpConfiguration(new HttpConfiguration("example.test", 8080, false, false, null)).build();

        assertEquals("http://example.test:8080/items", resolver.resolve(config, "/items", Map.of()));
    }

    @Test
    void shouldPreserveAbsoluteUrlWithoutDiscoveryConfiguration() {
        assertEquals("https://example.test/items?limit=1",
                     resolver.resolve(
                                      HttpPluginConfig.builder().build(),
                                      "https://example.test/items?limit=1",
                                      Map.of()));
    }

    @Test
    void shouldRequireCustomResolverForClientIdDiscovery() {
        final var config = HttpPluginConfig.builder().clientId("orders").build();

        final var error = assertThrows(WorkflowException.class, () -> resolver.resolve(config, "/items", Map.of()));

        assertEquals(WorkflowErrorType.INIT_ERROR, error.getErrorType());
    }

    @Test
    void shouldSupportHttpsWithoutExplicitPortOrPath() {
        final var config = HttpPluginConfig.builder()
                .httpConfiguration(new HttpConfiguration("example.test", null, true, false, null)).build();

        assertEquals("https://example.test/items", resolver.resolve(config, "/items", Map.of()));
        assertEquals("https://example.test", resolver.resolve(config, null, Map.of()));
    }
}
