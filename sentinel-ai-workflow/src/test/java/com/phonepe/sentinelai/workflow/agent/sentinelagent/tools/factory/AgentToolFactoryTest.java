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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.AgentToolFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.AgentToolContext;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.AgentToolExecutor;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolDefinition;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentToolFactoryTest {

    @Test
    void shouldCreateInvocationScopedContextsWithParsedInputAndParentContext() {
        final var executor = mock(AgentToolExecutor.class);
        when(executor.execute(any())).thenReturn(new ExternalTool.ExternalToolResponse("ok", ErrorType.SUCCESS));
        final var factory = new AgentToolFactory(executor, JsonUtils.createMapper());
        final var definition = AgentToolDefinition.builder()
                .id("fraud-check")
                .name("fraud_check")
                .description("Check an order for fraud")
                .agentPluginConfig(AgentPluginConfig.builder()
                        .id("fraud-agent")
                        .prompt("Check fraud")
                        .build())
                .build();
        final var tool = (ExternalTool) factory
                .createTools(new AgentToolCapabilityConfig(List.of(definition)))
                .get(0);
        final AgentRunContext<?> firstParent = mock(AgentRunContext.class);
        final AgentRunContext<?> secondParent = mock(AgentRunContext.class);

        tool.getCallable().apply(firstParent, "call-1", "{\"request\":{\"orderId\":\"order-1\"}}");
        tool.getCallable().apply(secondParent, "call-2", "{\"request\":{\"orderId\":\"order-2\"}}");

        final var captor = ArgumentCaptor.forClass(AgentToolContext.class);
        verify(executor, times(2)).execute(captor.capture());
        final var firstContext = captor.getAllValues().get(0);
        final var secondContext = captor.getAllValues().get(1);
        assertNotSame(firstContext, secondContext);
        assertEquals("order-1", firstContext.inputData().get("request").get("orderId").asText());
        assertEquals("order-2", secondContext.inputData().get("request").get("orderId").asText());
        assertSame(firstParent, firstContext.parentRunContext());
        assertSame(secondParent, secondContext.parentRunContext());
    }
}
