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

package com.phonepe.sentinelai.workflow.engine.node.plugins;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.core.agent.Fact;
import com.phonepe.sentinelai.core.agent.FactList;
import com.phonepe.sentinelai.core.agentmessages.AgentMessage;
import com.phonepe.sentinelai.core.model.ModelUsageStats;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.AgentToolContext;
import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentInput;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.options.AgentNodeExecutionOptions;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolDefinition;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgentPluginExecutorTest {

    @Test
    void shouldExecuteToolAgentWithoutMetadataWhenParentContextIsAbsent() {
        final var mapper = JsonUtils.createMapper();
        final var factory = mock(AgentFactory.class);
        @SuppressWarnings("unchecked") final WorkflowAgent<JsonNode, JsonNode> agent = mock(WorkflowAgent.class);
        when(factory.<JsonNode, JsonNode>createAgent(any())).thenReturn(agent);
        when(agent.executeAsync(any())).thenReturn(CompletableFuture.completedFuture(WorkflowAgentOutput
                .<JsonNode>builder()
                .data(mapper.createObjectNode())
                .build()));

        final var input = mapper.createObjectNode().put("orderId", "order-1");
        final var config = AgentPluginConfig.builder().id("fraud-agent").prompt("Check fraud").build();
        final var toolContext = new AgentToolContext(
                                                     AgentToolDefinition.builder()
                                                             .id("fraud-check")
                                                             .name("fraud_check")
                                                             .description("Check fraud")
                                                             .agentPluginConfig(config)
                                                             .build(),
                                                     input,
                                                     null);
        final var executor = new AgentPluginExecutor(factory, mock(TemplateResolverRegistry.class), mapper);
        executor.execute(config, toolContext);

        @SuppressWarnings("rawtypes") final var captor = ArgumentCaptor.forClass(WorkflowAgentInput.class);
        org.mockito.Mockito.verify(agent).executeAsync(captor.capture());
        assertSame(input, captor.getValue().request());
        assertNull(captor.getValue().requestMetadata());
    }

    @Test
    void shouldPropagateAgentContextWithNodeScopedSession() {
        final var mapper = JsonUtils.createMapper();
        final var factory = mock(AgentFactory.class);
        @SuppressWarnings("unchecked") final WorkflowAgent<JsonNode, JsonNode> agent = mock(WorkflowAgent.class);
        when(factory.<JsonNode, JsonNode>createAgent(any())).thenReturn(agent);
        when(agent.executeAsync(any())).thenReturn(CompletableFuture.completedFuture(WorkflowAgentOutput
                .<JsonNode>builder()
                .data(mapper.createObjectNode())
                .build()));

        final var fact = new FactList("customer", List.of(new Fact("tier", "gold")));
        final var oldMessage = mock(AgentMessage.class);
        final var metadata = AgentRequestMetadata.builder()
                .sessionId("customer-session")
                .userId("customer-1")
                .build();
        final var options = AgentNodeExecutionOptions.builder()
                .requestMetadata(metadata)
                .facts(List.of(fact))
                .oldMessages(List.of(oldMessage))
                .build();
        final var config = AgentPluginConfig.builder().id("reviewer").prompt("Review").build();
        final var node = AgentNode.builder()
                .id("review")
                .type(NodeType.AGENT)
                .config(config)
                .build();
        final var context = NodeExecutionContext.builder()
                .node(node)
                .executionContext(WorkflowExecutionContext.builder()
                        .templateId("order-workflow")
                        .nodeOptions(Map.of("review", options))
                        .build())
                .build();

        final var executor = new AgentPluginExecutor(factory, mock(TemplateResolverRegistry.class), mapper);
        executor.execute(config, context);

        @SuppressWarnings("rawtypes") final var captor = ArgumentCaptor.forClass(WorkflowAgentInput.class);
        org.mockito.Mockito.verify(agent).executeAsync(captor.capture());
        final var captured = captor.getValue();
        assertEquals("customer-session:order-workflow:review", captured.requestMetadata().getSessionId());
        assertEquals("customer-1", captured.requestMetadata().getUserId());
        assertEquals("customer-session", metadata.getSessionId());
        assertEquals(List.of(fact), captured.facts());
        assertSame(oldMessage, captured.oldMessages().get(0));
    }

    @Test
    void shouldPropagateParentMetadataWithToolScopedSession() {
        final var mapper = JsonUtils.createMapper();
        final var factory = mock(AgentFactory.class);
        @SuppressWarnings("unchecked") final WorkflowAgent<JsonNode, JsonNode> agent = mock(WorkflowAgent.class);
        when(factory.<JsonNode, JsonNode>createAgent(any())).thenReturn(agent);
        when(agent.executeAsync(any())).thenReturn(CompletableFuture.completedFuture(WorkflowAgentOutput
                .<JsonNode>builder()
                .data(mapper.createObjectNode())
                .build()));

        final var usageStats = mock(ModelUsageStats.class);
        final var metadata = AgentRequestMetadata.builder()
                .sessionId("customer-session:order-workflow:review")
                .runId("parent-run")
                .userId("customer-1")
                .customParams(Map.of("tenant", "merchant-1"))
                .usageStats(usageStats)
                .build();
        final var parentContext = new AgentRunContext<>(
                                                        "parent-run",
                                                        mapper.createObjectNode(),
                                                        metadata,
                                                        null,
                                                        List.of(),
                                                        usageStats,
                                                        null);
        final var config = AgentPluginConfig.builder().id("fraud-agent").prompt("Check fraud").build();
        final var toolContext = new AgentToolContext(
                                                     AgentToolDefinition.builder()
                                                             .id("fraud-check")
                                                             .name("fraud_check")
                                                             .description("Check fraud")
                                                             .agentPluginConfig(config)
                                                             .build(),
                                                     mapper.createObjectNode().set("request",
                                                                                   mapper.createObjectNode().put(
                                                                                                                 "orderId",
                                                                                                                 "order-1")),
                                                     parentContext);
        final var executor = new AgentPluginExecutor(factory, mock(TemplateResolverRegistry.class), mapper);
        executor.execute(config, toolContext);

        @SuppressWarnings("rawtypes") final var captor = ArgumentCaptor.forClass(WorkflowAgentInput.class);
        org.mockito.Mockito.verify(agent).executeAsync(captor.capture());
        final var captured = captor.getValue();
        assertEquals("order-1", ((JsonNode) captured.request()).get("orderId").asText());
        assertEquals("customer-session:order-workflow:review:tool:fraud-check",
                     captured.requestMetadata().getSessionId());
        assertEquals("customer-1", captured.requestMetadata().getUserId());
        assertEquals(Map.of("tenant", "merchant-1"), captured.requestMetadata().getCustomParams());
        assertSame(usageStats, captured.requestMetadata().getUsageStats());
        assertNull(captured.requestMetadata().getRunId());
    }
}
