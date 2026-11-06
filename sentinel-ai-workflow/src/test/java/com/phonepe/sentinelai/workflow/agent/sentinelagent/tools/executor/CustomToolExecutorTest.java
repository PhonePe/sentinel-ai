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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.CustomToolExecutor;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.CustomToolHandler;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.CustomToolContext;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.tools.CustomToolDefinition;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomToolExecutorTest {

    private static CustomToolDefinition definition(final String customType) {
        final var definition = new CustomToolDefinition() {
        };
        definition.setId("tool");
        definition.setName("tool");
        definition.setDescription("A tool");
        definition.setCustomType(customType);
        return definition;
    }

    private static CustomToolHandler handler(final String customType) {
        final var handler = mock(CustomToolHandler.class);
        when(handler.getCustomType()).thenReturn(customType);
        when(handler.execute(any(), any(), any()))
                .thenReturn(new ExternalTool.ExternalToolResponse(customType, ErrorType.SUCCESS));
        return handler;
    }

    @Test
    void shouldDispatchToMatchingHandlerWithArgumentsAndRunContext() {
        final var lookup = handler("lookup");
        final var notify = handler("notify");
        final var executor = new CustomToolExecutor(List.of(lookup, notify));
        final var definition = definition("lookup");
        final var input = JsonUtils.createMapper().createObjectNode().put("orderId", "order-1");
        final AgentRunContext<?> runContext = mock(AgentRunContext.class);

        final var response = executor.execute(new CustomToolContext(definition, input, runContext));

        assertEquals("lookup", response.response());
        verify(lookup).execute(definition, "{\"orderId\":\"order-1\"}", runContext);
        verify(notify, never()).execute(any(), any(), any());
    }

    @Test
    void shouldFailWhenNoHandlerRegisteredForCustomType() {
        final var executor = new CustomToolExecutor(List.of(handler("lookup")));
        final var context = new CustomToolContext(definition("unknown"),
                                                  JsonUtils.createMapper().createObjectNode(),
                                                  null);

        assertThrows(WorkflowException.class, () -> executor.execute(context));
    }

    @Test
    void shouldUseLastRegisteredHandlerForDuplicateCustomType() {
        final var first = handler("lookup");
        final var second = handler("lookup");
        final var executor = new CustomToolExecutor(List.of(first, second));
        final var input = JsonUtils.createMapper().createObjectNode();

        executor.execute(new CustomToolContext(definition("lookup"), input, null));

        verify(second).execute(any(), eq("{}"), any());
        verify(first, never()).execute(any(), any(), any());
    }
}
