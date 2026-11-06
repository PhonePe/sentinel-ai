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

import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.AgentToolExecutor;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.AgentToolContext;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentError;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;
import com.phonepe.sentinelai.workflow.engine.node.plugins.AgentPluginExecutor;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentToolExecutorTest {

    private final AgentPluginExecutor pluginExecutor = mock(AgentPluginExecutor.class);
    private final AgentToolExecutor executor = new AgentToolExecutor(pluginExecutor, JsonUtils.createMapper());
    private final AgentPluginConfig config = AgentPluginConfig.builder().id("reviewer").prompt("Review").build();
    private final AgentToolContext context = new AgentToolContext(
                                                                  AgentToolDefinition.builder().id("review").name(
                                                                                                                  "review")
                                                                          .description("Review request")
                                                                          .agentPluginConfig(config).build(),
                                                                  JsonUtils.createMapper().createObjectNode(),
                                                                  null);

    @Test
    void shouldMapAgentErrorToTemporaryToolFailure() {
        when(pluginExecutor.execute(config, context)).thenReturn(WorkflowAgentOutput
                .<JsonNode>builder()
                .error(WorkflowAgentError.error("MODEL_ERROR", "rate limited")).build());

        final var result = executor.execute(context);

        assertEquals(ErrorType.TOOL_CALL_TEMPORARY_FAILURE, result.error());
        assertEquals("Agent execution failed: rate limited", result.response());
    }

    @Test
    void shouldMapThrownExceptionToTemporaryToolFailure() {
        when(pluginExecutor.execute(config, context)).thenThrow(new IllegalStateException("unavailable"));

        final var result = executor.execute(context);

        assertEquals(ErrorType.TOOL_CALL_TEMPORARY_FAILURE, result.error());
        assertEquals("Agent tool execution error: unavailable", result.response());
    }

    @Test
    void shouldReturnEmptyObjectForSuccessfulNullOutput() {
        when(pluginExecutor.execute(config, context)).thenReturn(WorkflowAgentOutput
                .<JsonNode>builder().build());

        final var result = executor.execute(context);

        assertEquals(ErrorType.SUCCESS, result.error());
        assertEquals("{}", result.response());
    }

    @Test
    void shouldSerializeSuccessfulOutputAndDelegateOriginalContext() {
        when(pluginExecutor.execute(config, context)).thenReturn(WorkflowAgentOutput
                .<JsonNode>builder()
                .data(JsonUtils.createMapper().createObjectNode().put("decision", "approve")).build());

        final var result = executor.execute(context);

        assertEquals(ErrorType.SUCCESS, result.error());
        assertEquals("{\"decision\":\"approve\"}", result.response());
        verify(pluginExecutor).execute(config, context);
    }
}
