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

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.node.plugins.AgentPluginExecutor;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.AgentNodeExecutionMetadata;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

/**
 * Executor for AGENT workflow nodes.
 *
 * <p>Delegates to {@link AgentPluginExecutor#execute(AgentPluginConfig, NodeExecutionContext)} which
 * creates (or retrieves from cache) the agent via the factory and invokes it.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class AgentNodeExecutor implements NodeExecutor {

    private static final NodeType NODE_TYPE = NodeType.AGENT;
    private static final String ERROR_FIELD = "error";
    private static final String SUCCESS_FIELD = "success";

    private final AgentPluginExecutor agentPluginExecutor;
    private final ObjectMapper mapper;

    @Override
    public NodeExecutionData<JsonNode> execute(final NodeExecutionContext context) {

        if (!(context.getNode() instanceof AgentNode agentNode)) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "Expected AgentNode but got: " + context.getNode().getClass());
        }

        final var baseConfig = agentNode.getConfig();

        // The UI writes description to both WorkflowNode.description and
        // AgentPluginConfig.description. As a safety net, fall back to
        // the node-level description when config.description is absent.
        final var config = baseConfig.description() == null
                && agentNode.getDescription() != null
                        ? baseConfig.toBuilder().description(agentNode.getDescription()).build()
                        : baseConfig;

        log.info("Executing agent node: {} with agentId: {}", agentNode.getId(), config.id());

        final var agentOutput = agentPluginExecutor.execute(config, context);
        final var metadata = new AgentNodeExecutionMetadata(agentOutput.newMessages(),
                                                            agentOutput.allMessages(),
                                                            agentOutput.usage(),
                                                            agentOutput.error());

        if (!agentOutput.isSuccess()) {
            final var error = agentOutput.error();
            final var errorMessage = Objects.isNull(error)
                    ? "Unknown agent error"
                    : Objects.requireNonNullElse(error.message(), "Unknown agent error");
            log.error("Agent {} returned error: {}", config.id(), errorMessage);
            return NodeExecutionData.<JsonNode>builder()
                    .data(mapper.createObjectNode()
                            .put(ERROR_FIELD, errorMessage)
                            .put(SUCCESS_FIELD, false))
                    .metadata(metadata)
                    .build();
        }

        final var rawData = Objects.requireNonNullElseGet(agentOutput.data(),
                                                          mapper::createObjectNode);

        return NodeExecutionData.<JsonNode>builder()
                .data(rawData)
                .metadata(metadata)
                .build();
    }

    @Override
    public NodeType getNodeType() {
        return NODE_TYPE;
    }
}
