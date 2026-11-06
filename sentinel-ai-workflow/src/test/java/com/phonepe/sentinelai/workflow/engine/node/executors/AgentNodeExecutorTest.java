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

package com.phonepe.sentinelai.workflow.engine.node.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.agentmessages.AgentMessage;
import com.phonepe.sentinelai.core.model.ModelUsageStats;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentError;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.node.plugins.AgentPluginExecutor;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.AgentNodeExecutionMetadata;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentNodeExecutorTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final AgentPluginExecutor pluginExecutor = mock(AgentPluginExecutor.class);
    private final AgentNodeExecutor executor = new AgentNodeExecutor(pluginExecutor, MAPPER);

    private static AgentPluginConfig config() {
        return AgentPluginConfig.builder()
                .id("agent-1")
                .prompt("You are helpful")
                .build();
    }

    private static NodeExecutionContext contextFor(final AgentNode node) {
        return NodeExecutionContext.builder()
                .node(node)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();
    }

    @Test
    void shouldFallBackToNodeDescriptionWhenConfigDescriptionMissing() {
        when(pluginExecutor.execute(any(AgentPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .data(MAPPER.createObjectNode())
                        .error(WorkflowAgentError.success())
                        .build());
        final var node = AgentNode.builder()
                .id("a")
                .type(NodeType.AGENT)
                .description("node-level-desc")
                .config(config())
                .build();

        final var result = executor.execute(contextFor(node));
        verify(pluginExecutor).execute(
                                       eq(node.getConfig().toBuilder().description("node-level-desc").build()),
                                       any(NodeExecutionContext.class));
        assertTrue(result.data().isObject());
    }

    @Test
    void shouldKeepPlainTextOutputAsIs() {
        final JsonNode data = MAPPER.getNodeFactory().textNode("hello world");
        when(pluginExecutor.execute(any(AgentPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .data(data)
                        .error(WorkflowAgentError.success())
                        .build());
        final var node = AgentNode.builder().id("a").type(NodeType.AGENT).config(config()).build();

        final var result = executor.execute(contextFor(node));

        assertTrue(result.data().isTextual());
        assertEquals("hello world", result.data().asText());
    }

    @Test
    void shouldPassThroughRawTextNodeData() {
        final JsonNode data = MAPPER.getNodeFactory().textNode("{\"score\":8}");
        when(pluginExecutor.execute(any(AgentPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .data(data)
                        .error(WorkflowAgentError.success())
                        .build());
        final var node = AgentNode.builder().id("a").type(NodeType.AGENT).config(config()).build();

        final var result = executor.execute(contextFor(node));

        // The executor returns the agent's raw data unchanged.
        assertTrue(result.data().isTextual());
        assertEquals("{\"score\":8}", result.data().asText());
    }

    @Test
    void shouldReportNodeType() {
        assertEquals(NodeType.AGENT, executor.getNodeType());
    }

    @Test
    void shouldReturnAgentDataOnSuccess() {
        final JsonNode data = MAPPER.createObjectNode().put("answer", "42");
        final var newMessage = mock(AgentMessage.class);
        final var oldMessage = mock(AgentMessage.class);
        final var usage = new ModelUsageStats().incrementTotalTokens(15);
        when(pluginExecutor.execute(any(AgentPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .data(data)
                        .error(WorkflowAgentError.success())
                        .newMessages(List.of(newMessage))
                        .allMessages(List.of(oldMessage, newMessage))
                        .usage(usage)
                        .build());
        final var node = AgentNode.builder().id("a").type(NodeType.AGENT).config(config()).build();

        final var result = executor.execute(contextFor(node));

        assertEquals("42", result.data().get("answer").asText());
        final var metadata = (AgentNodeExecutionMetadata) result.metadata();
        assertEquals(List.of(newMessage), metadata.newMessages());
        assertEquals(List.of(oldMessage, newMessage), metadata.allMessages());
        assertSame(usage, metadata.usage());
        assertTrue(metadata.error().isSuccess());
    }

    @Test
    void shouldReturnErrorPayloadWhenAgentFails() {
        final var message = mock(AgentMessage.class);
        final var usage = new ModelUsageStats().incrementTotalTokens(3);
        when(pluginExecutor.execute(any(AgentPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .error(WorkflowAgentError.error("BOOM", "kaboom"))
                        .newMessages(List.of(message))
                        .allMessages(List.of(message))
                        .usage(usage)
                        .build());
        final var node = AgentNode.builder().id("a").type(NodeType.AGENT).config(config()).build();

        final var result = executor.execute(contextFor(node));

        assertFalse(result.data().get("success").asBoolean());
        assertEquals("kaboom", result.data().get("error").asText());
        final var metadata = (AgentNodeExecutionMetadata) result.metadata();
        assertEquals(List.of(message), metadata.newMessages());
        assertSame(usage, metadata.usage());
        assertEquals("BOOM", metadata.error().errorType());
        assertEquals("kaboom", metadata.error().message());
    }

    @Test
    void shouldThrowWhenNodeIsNotAgentNode() {
        final var transform = TransformNode.builder().id("t").type(NodeType.TRANSFORM).build();
        final var context = NodeExecutionContext.builder()
                .node(transform)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> executor.execute(context));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }

    @Test
    void shouldTreatNullErrorAsSuccess() {
        when(pluginExecutor.execute(eq(config()), any(NodeExecutionContext.class)))
                .thenReturn(WorkflowAgentOutput.<JsonNode>builder()
                        .data(MAPPER.createObjectNode().put("k", "v"))
                        .build());
        final var node = AgentNode.builder().id("a").type(NodeType.AGENT).config(config()).build();

        final var result = executor.execute(contextFor(node));

        assertEquals("v", result.data().get("k").asText());
    }
}
