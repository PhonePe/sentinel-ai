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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.CustomToolFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.CustomToolContext;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.CustomToolExecutor;
import com.phonepe.sentinelai.workflow.models.tools.CustomToolCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.CustomToolDefinition;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomToolFactoryTest {

    @Test
    void shouldPassParsedInputAndRunContextToExecutor() {
        final var executor = mock(CustomToolExecutor.class);
        when(executor.execute(any())).thenReturn(new ExternalTool.ExternalToolResponse("ok", ErrorType.SUCCESS));
        final var factory = new CustomToolFactory(executor, JsonUtils.createMapper());
        final var definition = new CustomToolDefinition() {
        };
        definition.setId("lookup");
        definition.setName("lookup");
        definition.setDescription("Look up an order");
        definition.setCustomType("order-lookup");
        final var tool = (ExternalTool) factory
                .createTools(new CustomToolCapabilityConfig(List.of(definition)))
                .get(0);
        final AgentRunContext<?> firstRun = mock(AgentRunContext.class);
        final AgentRunContext<?> secondRun = mock(AgentRunContext.class);

        tool.getCallable().apply(firstRun, "call-1", "{\"orderId\":\"order-1\"}");
        tool.getCallable().apply(secondRun, "call-2", "{\"orderId\":\"order-2\"}");

        final var captor = ArgumentCaptor.forClass(CustomToolContext.class);
        verify(executor, times(2)).execute(captor.capture());
        final var firstContext = captor.getAllValues().get(0);
        final var secondContext = captor.getAllValues().get(1);
        assertSame(definition, firstContext.toolDefinition());
        assertEquals("order-1", firstContext.inputData().get("orderId").asText());
        assertEquals("order-2", secondContext.inputData().get("orderId").asText());
        assertSame(firstRun, firstContext.runContext());
        assertSame(secondRun, secondContext.runContext());
    }
}
