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

package com.phonepe.sentinelai.workflow.agent.sentinelagent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.SentinelAgent;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.core.agent.AgentInput;
import com.phonepe.sentinelai.core.agent.AgentOutput;
import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.agent.Fact;
import com.phonepe.sentinelai.core.agent.FactList;
import com.phonepe.sentinelai.core.agentmessages.AgentMessage;
import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.errors.SentinelError;
import com.phonepe.sentinelai.core.model.ModelUsageStats;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentInput;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SentinelAgentTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private static WorkflowAgentInput<JsonNode> input() {
        return WorkflowAgentInput.<JsonNode>builder()
                .request(MAPPER.createObjectNode().put("q", "hi"))
                .build();
    }

    @Test
    void shouldConvertSentinelErrorOutput() throws Exception {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final AgentOutput<JsonNode> output = AgentOutput.error(
                                                               List.of(),
                                                               null,
                                                               SentinelError.error(ErrorType.UNKNOWN));
        when(configuredAgent.executeAsync(any())).thenReturn(CompletableFuture.completedFuture(output));

        final var agent = new SentinelAgent("id-1", "d", configuredAgent, MAPPER);
        final var result = agent.executeAsync(input()).get();

        assertFalse(result.isSuccess());
        assertEquals(ErrorType.UNKNOWN.name(), result.error().errorType());
    }

    @Test
    void shouldConvertSuccessfulOutput() throws Exception {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final JsonNode data = MAPPER.createObjectNode().put("answer", "42");
        final var newMessage = mock(AgentMessage.class);
        final var oldMessage = mock(AgentMessage.class);
        final var usage = new ModelUsageStats().incrementRequestTokens(10).incrementResponseTokens(5);
        final AgentOutput<JsonNode> output = AgentOutput.success(
                                                                 data,
                                                                 List.of(newMessage),
                                                                 List.of(oldMessage, newMessage),
                                                                 usage);
        when(configuredAgent.executeAsync(any())).thenReturn(CompletableFuture.completedFuture(output));

        final var agent = new SentinelAgent("id-1", "d", configuredAgent, MAPPER);
        final var result = agent.executeAsync(input()).get();

        assertTrue(result.isSuccess());
        assertEquals("42", result.data().get("answer").asText());
        assertEquals(List.of(newMessage), result.newMessages());
        assertEquals(List.of(oldMessage, newMessage), result.allMessages());
        assertSame(usage, result.usage());
    }

    @Test
    void shouldExposeIdAndDescription() {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final var agent = new SentinelAgent("id-1", "does things", configuredAgent, MAPPER);

        assertEquals("id-1", agent.getId());
        assertEquals("does things", agent.getDescription());
    }

    @Test
    void shouldMapExceptionalCompletionToExecutionError() throws Exception {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final var failed = new CompletableFuture<AgentOutput<JsonNode>>();
        failed.completeExceptionally(new RuntimeException("kaboom"));
        when(configuredAgent.executeAsync(any())).thenReturn(failed);

        final var agent = new SentinelAgent("id-1", "d", configuredAgent, MAPPER);
        final var result = agent.executeAsync(input()).get();

        assertFalse(result.isSuccess());
        assertEquals("EXECUTION_ERROR", result.error().errorType());
        assertTrue(result.error().message().contains("kaboom"));
    }

    @Test
    void shouldPassMemoryContextThroughToConfiguredAgent() throws Exception {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final AgentOutput<JsonNode> output = AgentOutput.success(MAPPER.createObjectNode(), List.of(), List.of(), null);
        final var captor = org.mockito.ArgumentCaptor.forClass(AgentInput.class);
        when(configuredAgent.executeAsync(captor.capture()))
                .thenReturn(CompletableFuture.completedFuture(output));
        final var metadata = AgentRequestMetadata.builder().sessionId("session").userId("user").build();
        final var fact = new FactList("customer", List.of(new Fact("tier", "gold")));
        final var message = mock(AgentMessage.class);
        final var workflowInput = WorkflowAgentInput.<JsonNode>builder()
                .request(MAPPER.createObjectNode())
                .requestMetadata(metadata)
                .facts(List.of(fact))
                .oldMessages(List.of(message))
                .build();

        final var agent = new SentinelAgent("id-1", "d", configuredAgent, MAPPER);
        agent.executeAsync(workflowInput).get();

        @SuppressWarnings("unchecked") final AgentInput<JsonNode> captured = captor.getValue();
        assertEquals(metadata, captured.getRequestMetadata());
        assertEquals(List.of(fact), captured.getFacts());
        assertEquals(List.of(message), captured.getOldMessages());
    }

    @Test
    void shouldPassRequestThroughToConfiguredAgent() throws Exception {
        final var configuredAgent = mock(ConfiguredAgent.class);
        final AgentOutput<JsonNode> output = AgentOutput.success(MAPPER.createObjectNode(), List.of(), List.of(), null);
        final var captor = org.mockito.ArgumentCaptor.forClass(AgentInput.class);
        when(configuredAgent.executeAsync(captor.capture()))
                .thenReturn(CompletableFuture.completedFuture(output));

        final var agent = new SentinelAgent("id-1", "d", configuredAgent, MAPPER);
        agent.executeAsync(input()).get();

        @SuppressWarnings("unchecked") final AgentInput<JsonNode> captured = captor.getValue();
        assertEquals("hi", captured.getRequest().get("q").asText());
    }
}
