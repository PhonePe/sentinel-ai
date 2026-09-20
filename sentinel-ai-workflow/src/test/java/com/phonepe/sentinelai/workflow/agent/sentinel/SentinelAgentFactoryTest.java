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

package com.phonepe.sentinelai.workflow.agent.sentinel;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.core.agent.AgentExtension;
import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.ModelFactoryRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.ToolBoxBuilder;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SentinelAgentFactoryTest {

    @Test
    void shouldCreateExtensionsOnceForEachCachedAgent() {
        final var modelFactoryRegistry = mock(ModelFactoryRegistry.class);
        when(modelFactoryRegistry.resolveModel(any(), isNull())).thenReturn(mock(Model.class));
        final var extensionCount = new AtomicInteger();
        final SentinelAgentExtensionSupplier supplier = config -> {
            extensionCount.incrementAndGet();
            @SuppressWarnings("unchecked") final AgentExtension<String, String, ConfiguredAgent.RootAgent> extension =
                    mock(AgentExtension.class);
            when(extension.name()).thenReturn("test-extension");
            return extension;
        };
        final var factory = new SentinelAgentFactory(
                                                     modelFactoryRegistry,
                                                     mock(ToolBoxBuilder.class),
                                                     JsonUtils.createMapper(),
                                                     List.of(supplier));
        final var config = AgentPluginConfig.builder()
                .id("agent")
                .description("Agent")
                .prompt("Respond")
                .modelConfiguration(ModelConfig.builder()
                        .source(OpenAIModelSource.builder()
                                .name("gpt-4o")
                                .apiKey("test")
                                .baseUrl("http://localhost")
                                .build())
                        .settings(ModelSettings.builder().build())
                        .build())
                .build();

        factory.createAgent(config);
        factory.createAgent(config);

        assertEquals(1, extensionCount.get());
    }
}
