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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory.HttpToolFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.HttpToolContext;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.HttpToolExecutor;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.node.HttpMethod;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.HttpCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.HttpToolDefinition;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameter;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameterType;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HttpToolFactoryTest {

    private final HttpToolExecutor executor = mock(HttpToolExecutor.class);
    private final HttpToolFactory factory = new HttpToolFactory(executor, JsonUtils.createMapper());
    private final HttpToolDefinition definition = HttpToolDefinition.builder()
            .id("lookup").name("lookup_order").description("Look up an order")
            .parameters(Map.of("orderId",
                               ToolParameter.builder().type(ToolParameterType.STRING).required(true).build()))
            .httpConfig(HttpPluginConfig.builder().requestSpec(
                                                               HttpRequestSpec.builder().method(HttpMethod.GET).url(
                                                                                                                    "/orders/{orderId}")
                                                                       .build()).build()).build();
    private final HttpCapabilityConfig config = new HttpCapabilityConfig("orders", List.of(definition));

    @Test
    void shouldCacheToolsByIdUntilExplicitlyCleared() {
        final var first = factory.createTools(config).get(0);
        assertSame(first, factory.createTools(config).get(0));

        factory.clearCache();

        assertNotSame(first, factory.createTools(config).get(0));
    }

    @Test
    void shouldCreateInvocationScopedContextsWithParsedArguments() {
        when(executor.execute(any())).thenReturn(new ExternalTool.ExternalToolResponse("ok", ErrorType.SUCCESS));
        final var tool = (ExternalTool) factory.createTools(config).get(0);

        tool.getCallable().apply(null, "call-1", "{\"orderId\":\"one\"}");
        tool.getCallable().apply(null, "call-2", "{\"orderId\":\"two\"}");

        final var captor = ArgumentCaptor.forClass(HttpToolContext.class);
        verify(executor, times(2)).execute(captor.capture());
        final var first = captor.getAllValues().get(0);
        final var second = captor.getAllValues().get(1);
        assertNotSame(first, second);
        assertSame(definition, first.toolDefinition());
        assertEquals("one", first.inputData().get("orderId").asText());
        assertEquals("two", second.inputData().get("orderId").asText());
        assertEquals("orders-http", factory.toolBoxName(config));
    }

    @Test
    void shouldRejectInvalidJsonBeforeInvokingExecutor() {
        final var tool = (ExternalTool) factory.createTools(config).get(0);

        final var error = assertThrows(WorkflowException.class,
                                       () -> tool.getCallable().apply(null, "call-1", "{invalid"));

        assertEquals(WorkflowErrorType.INVALID_INPUT, error.getErrorType());
        verify(executor, never()).execute(any());
    }
}
