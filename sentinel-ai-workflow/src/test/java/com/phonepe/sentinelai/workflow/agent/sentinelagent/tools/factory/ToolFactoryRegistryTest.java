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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolFactory;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.ToolFactoryRegistry;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolFactoryRegistryTest {

    private static ToolFactory factoryOf(final AgentCapabilityType type) {
        final var factory = mock(ToolFactory.class);
        when(factory.getCapabilityType()).thenReturn(type);
        return factory;
    }

    @Test
    void shouldExposeRegisteredKeys() {
        final var registry = new ToolFactoryRegistry(Set.of(
                                                            factoryOf(AgentCapabilityType.HTTP),
                                                            factoryOf(AgentCapabilityType.CUSTOM)));

        assertEquals(Set.of(AgentCapabilityType.HTTP, AgentCapabilityType.CUSTOM), registry.registeredKeys());
    }

    @Test
    void shouldResolveFactoryByType() {
        final var httpFactory = factoryOf(AgentCapabilityType.HTTP);
        final var registry = new ToolFactoryRegistry(Set.of(httpFactory, factoryOf(AgentCapabilityType.AGENT)));

        assertSame(httpFactory, registry.getFactory(AgentCapabilityType.HTTP));
    }

    @Test
    void shouldThrowWhenTypeNotRegistered() {
        final var registry = new ToolFactoryRegistry(Set.of(factoryOf(AgentCapabilityType.HTTP)));

        final var ex = assertThrows(WorkflowException.class,
                                    () -> registry.getFactory(AgentCapabilityType.CUSTOM));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }
}
