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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolBoxBuilder;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolFactory;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolFactoryRegistry;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolBoxBuilderTest {

    @Test
    void shouldReturnEmptyListForEmptyCapabilities() {
        final var registry = new ToolFactoryRegistry(Set.of());
        final var builder = new ToolBoxBuilder(registry);

        assertTrue(builder.buildToolBoxes(List.of()).isEmpty());
    }

    @Test
    void shouldReturnEmptyListForNullCapabilities() {
        final var registry = new ToolFactoryRegistry(Set.of());
        final var builder = new ToolBoxBuilder(registry);

        assertTrue(builder.buildToolBoxes(null).isEmpty());
    }

    @Test
    void shouldSkipCapabilityWhenFactoryProducesNoTools() {
        final var factory = mock(ToolFactory.class);
        when(factory.getCapabilityType()).thenReturn(AgentCapabilityType.HTTP);
        when(factory.createTools(any())).thenReturn(List.of());

        final var registry = new ToolFactoryRegistry(Set.of(factory));
        final var builder = new ToolBoxBuilder(registry);

        final var capability = mock(AgentCapabilityConfig.class);
        when(capability.getType()).thenReturn(AgentCapabilityType.HTTP);

        assertTrue(builder.buildToolBoxes(List.of(capability)).isEmpty());
    }
}
