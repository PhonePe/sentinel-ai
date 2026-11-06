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

package com.phonepe.sentinelai.workflow.agent.sentinelagent;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.SentinelAgentExtensionSupplier;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.SentinelAgentFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.core.agent.AgentExtension;
import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.ModelFactoryRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolBoxBuilder;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SentinelAgentFactoryTest {

    private final ModelFactoryRegistry modelFactoryRegistry = mock(ModelFactoryRegistry.class);
    private final AtomicInteger extensionCount = new AtomicInteger();
    private SentinelAgentFactory factory;
    private AgentPluginConfig config;

    @BeforeEach
    void setUp() {
        when(modelFactoryRegistry.resolveModel(any(), isNull())).thenReturn(mock(Model.class));
        final SentinelAgentExtensionSupplier supplier = config -> {
            extensionCount.incrementAndGet();
            @SuppressWarnings("unchecked") final AgentExtension<String, String, ConfiguredAgent.RootAgent> extension = mock(AgentExtension.class);
            when(extension.name()).thenReturn("test-extension");
            return extension;
        };
        factory = new SentinelAgentFactory(
                                           modelFactoryRegistry,
                                           mock(ToolBoxBuilder.class),
                                           JsonUtils.createMapper(),
                                           List.of(supplier));
        config = AgentPluginConfig.builder()
                .id("agent")
                .version("1")
                .description("Agent")
                .prompt("Respond")
                .modelConfiguration(ModelConfig.builder()
                        .protocol(ModelProtocol.CHAT_COMPLETIONS)
                        .source(OpenAIModelSource.builder()
                                .name("gpt-4o")
                                .apiKey("test")
                                .baseUrl("http://localhost")
                                .build())
                        .settings(ModelSettings.builder().build())
                        .build())
                .build();
    }

    @Test
    void shouldBuildUnversionedAgentOnlyOnceForConcurrentRequests() {
        final var unversioned = config.toBuilder().version(null).build();

        IntStream.range(0, 20).parallel().forEach(index -> factory.createAgent(unversioned));

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldBuildVersionedAgentOnlyOnceForConcurrentRequests() {
        IntStream.range(0, 20).parallel().forEach(index -> factory.createAgent(config));

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldCacheUnversionedAgents() {
        factory.createAgent(config.toBuilder().version(null).build());
        factory.createAgent(config.toBuilder().version(null).build());

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldKeepAgentIdsIndependentAndNeverAppendVersion() {
        assertEquals("agent", factory.createAgent(config).getId());
        assertEquals("other", factory.createAgent(config.toBuilder().id("other").build()).getId());
        factory.createAgent(config);

        assertEquals(2, extensionCount.get());
    }

    @Test
    void shouldNotCacheFailedConstruction() {
        when(modelFactoryRegistry.resolveModel(any(), isNull()))
                .thenThrow(new IllegalStateException("Model unavailable"))
                .thenReturn(mock(Model.class));

        assertThrows(IllegalStateException.class, () -> factory.createAgent(config));
        factory.createAgent(config);
        factory.createAgent(config);

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldNotCompareConfigurationWhenClientKeepsVersionNull() {
        final var unversioned = config.toBuilder().version(null).build();
        factory.createAgent(unversioned);
        factory.createAgent(unversioned.toBuilder().prompt("Updated prompt").description("Updated description")
                .build());

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldNotCompareConfigurationWhenClientKeepsVersionUnchanged() {
        factory.createAgent(config);
        factory.createAgent(config.toBuilder().prompt("Updated prompt").description("Updated description").build());

        assertEquals(1, extensionCount.get());
    }

    @Test
    void shouldRebuildAfterCacheIsCleared() {
        factory.createAgent(config);
        factory.clearCaches();
        factory.createAgent(config);

        assertEquals(2, extensionCount.get());
    }

    @Test
    void shouldRebuildUnversionedAgentAfterCacheIsCleared() {
        final var unversioned = config.toBuilder().version(null).build();
        factory.createAgent(unversioned);
        factory.clearCaches();
        factory.createAgent(unversioned);

        assertEquals(2, extensionCount.get());
    }

    @Test
    void shouldReplaceCachedAgentWhenSwitchingBetweenVersionedAndUnversionedConfigs() {
        final var unversioned = config.toBuilder().version(null).build();
        factory.createAgent(config);
        assertEquals(1, extensionCount.get());

        factory.createAgent(unversioned);
        factory.createAgent(unversioned);
        assertEquals(2, extensionCount.get());

        factory.createAgent(config);
        factory.createAgent(config);

        assertEquals(3, extensionCount.get());
    }

    @Test
    void shouldReuseAgentForSameVersionAndRebuildWhenVersionChanges() {
        factory.createAgent(config);
        factory.createAgent(config);
        assertEquals(1, extensionCount.get());

        factory.createAgent(config.toBuilder().version("2").build());
        assertEquals(2, extensionCount.get());
    }
}
