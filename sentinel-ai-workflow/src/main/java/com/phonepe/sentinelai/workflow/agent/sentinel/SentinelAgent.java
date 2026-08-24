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

package com.phonepe.sentinelai.workflow.agent.sentinel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.core.agent.AgentInput;
import com.phonepe.sentinelai.core.agent.AgentSetup;
import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentError;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentInput;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Sentinel AI implementation of {@link WorkflowAgent}.
 * Wraps Sentinel's {@link ConfiguredAgent} to conform to the workflow engine's generic agent
 * interface. This allows the engine's business logic to remain independent of the Sentinel AI
 * library.
 *
 * <p>Each instance is identified by an immutable string ID that matches the
 * {@code id} set in {@link com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig},
 * so agents can be cached and invalidated by ID.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class SentinelAgent implements WorkflowAgent<JsonNode, JsonNode> {

    private static final String EXECUTING_AGENT_LOG = "Executing Sentinel agent id={}";
    private static final String EXECUTION_ERROR_LOG = "Error executing Sentinel agent id={}";
    private static final String EXECUTION_ERROR_TYPE = "EXECUTION_ERROR";
    private static final String EXECUTION_ERROR_MESSAGE_PREFIX = "Agent execution failed: ";
    private static final String INPUT_TOKENS_KEY = "inputTokens";
    private static final String OUTPUT_TOKENS_KEY = "outputTokens";
    private static final String TOTAL_TOKENS_KEY = "totalTokens";
    private static final String MESSAGE_COUNT_KEY = "messageCount";
    private static final String NEW_MESSAGE_COUNT_KEY = "newMessageCount";

    private final String id;
    @Getter
    private final String description;
    private final ConfiguredAgent sentinelAgent;
    private final ObjectMapper mapper;

    @Override
    public CompletableFuture<WorkflowAgentOutput<JsonNode>> executeAsync(final WorkflowAgentInput<JsonNode> input) {
        log.debug(EXECUTING_AGENT_LOG, id);

        final var sentinelInput = convertToSentinelInput(input);

        return sentinelAgent.executeAsync(sentinelInput)
                .thenApply(this::convertFromSentinelOutput)
                .exceptionally(throwable -> {
                    log.error(EXECUTION_ERROR_LOG, id, throwable);
                    return WorkflowAgentOutput.<JsonNode>builder()
                            .error(WorkflowAgentError.error(
                                                            EXECUTION_ERROR_TYPE,
                                                            EXECUTION_ERROR_MESSAGE_PREFIX + throwable.getMessage(),
                                                            throwable.toString()))
                            .build();
                });
    }

    @Override
    public String getId() {
        return id;
    }

    /**
     * Convert Sentinel error to workflow agent error format.
     */
    private WorkflowAgentError convertError(final com.phonepe.sentinelai.core.errors.SentinelError sentinelError) {
        if (Objects.isNull(sentinelError) || ErrorType.SUCCESS.equals(sentinelError.getErrorType())) {
            return WorkflowAgentError.success();
        }

        return WorkflowAgentError.builder()
                .errorType(sentinelError.getErrorType().name())
                .message(sentinelError.getMessage())
                .build();
    }

    /**
     * Convert Sentinel AI output to workflow agent output format.
     */
    private WorkflowAgentOutput<JsonNode> convertFromSentinelOutput(
                                                                    final com.phonepe.sentinelai.core.agent.AgentOutput<JsonNode> sentinelOutput) {

        final var workflowError = convertError(sentinelOutput.getError());

        final var usage = new HashMap<String, Object>();
        if (!Objects.isNull(sentinelOutput.getUsage())) {
            usage.put(INPUT_TOKENS_KEY, sentinelOutput.getUsage().getRequestTokens());
            usage.put(OUTPUT_TOKENS_KEY, sentinelOutput.getUsage().getResponseTokens());
            usage.put(TOTAL_TOKENS_KEY, sentinelOutput.getUsage().getTotalTokens());
        }

        final var metadata = new HashMap<String, Object>();
        if (!Objects.isNull(sentinelOutput.getAllMessages())) {
            metadata.put(MESSAGE_COUNT_KEY, sentinelOutput.getAllMessages().size());
        }
        if (!Objects.isNull(sentinelOutput.getNewMessages())) {
            metadata.put(NEW_MESSAGE_COUNT_KEY, sentinelOutput.getNewMessages().size());
        }

        return WorkflowAgentOutput.<JsonNode>builder()
                .data(sentinelOutput.getData())
                .error(workflowError)
                .usage(usage)
                .metadata(metadata)
                .build();
    }

    /**
     * Convert workflow agent input to Sentinel AI input format.
     */
    private AgentInput<JsonNode> convertToSentinelInput(final WorkflowAgentInput<JsonNode> workflowInput) {
        final var agentSetup = AgentSetup.builder()
                .mapper(mapper)
                .build();

        return AgentInput.<JsonNode>builder()
                .request(workflowInput.request())
                .agentSetup(agentSetup)
                .build();
    }
}
