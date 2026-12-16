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
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.AgentToolContext;
import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentInput;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.engine.utils.WorkflowExecutionContextUtils;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.options.AgentNodeExecutionOptions;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import lombok.RequiredArgsConstructor;

import java.util.concurrent.ExecutionException;

/**
 * Shared execution for agent plugins across nodes and tools.
 */
@RequiredArgsConstructor
public class AgentPluginExecutor
        extends
        PluginExecutor<AgentPluginConfig, WorkflowAgentOutput<JsonNode>, AgentToolContext> {

    private static final String REQUEST_FIELD = "request";

    private final AgentFactory agentFactory;
    private final TemplateResolverRegistry resolverRegistry;
    private final ObjectMapper mapper;

    /**
     * Execute an agent invoked as a tool while preserving its parent run metadata.
     */
    @Override
    public WorkflowAgentOutput<JsonNode> execute(final AgentPluginConfig config,
                                                 final AgentToolContext context) {
        final var agent = agentFactory.<JsonNode, JsonNode>createAgent(config);
        final var arguments = context.inputData();
        final var inputData = arguments.has(REQUEST_FIELD)
                ? arguments.get(REQUEST_FIELD)
                : arguments;
        final var parentContext = context.parentRunContext();
        final var parentMetadata = parentContext == null
                ? null
                : parentContext.getRequestMetadata();
        final var options = AgentNodeExecutionOptions.builder()
                .requestMetadata(toolScopedMetadata(parentMetadata, context.toolId()))
                .build();
        return executeAgent(agent, inputData, options, null, null);
    }

    @Override
    public WorkflowAgentOutput<JsonNode> execute(final AgentPluginConfig config, final NodeExecutionContext context) {

        final var node = context.getNode();
        final var bodyTemplate = (node instanceof AgentNode an) ? an.getBodyTemplate() : null;

        final JsonNode inputData;
        if (bodyTemplate != null) {
            final var evalContext = WorkflowExecutionContextUtils.buildEvaluationContext(context, mapper);
            final var resolver = resolverRegistry.getResolver(bodyTemplate.getResolverType());
            inputData = resolver.resolve(bodyTemplate, evalContext);
        }
        else {
            inputData = mapper.createObjectNode();
        }

        final var agent = agentFactory.<JsonNode, JsonNode>createAgent(config);
        final var executionContext = context.getExecutionContext();
        final var nodeOptions = executionContext == null
                ? null
                : executionContext.getNodeOptions().get(node.getId());
        if (nodeOptions != null && !(nodeOptions instanceof AgentNodeExecutionOptions)) {
            throw WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                          "Expected agent execution options for node: " + node.getId());
        }
        final var options = nodeOptions == null
                ? AgentNodeExecutionOptions.empty()
                : (AgentNodeExecutionOptions) nodeOptions;
        final var templateId = executionContext == null
                ? null
                : executionContext.getTemplateId();
        return executeAgent(agent, inputData, options, templateId, node.getId());
    }

    private WorkflowAgentOutput<JsonNode> executeAgent(final WorkflowAgent<JsonNode, JsonNode> agent,
                                                       final JsonNode inputData,
                                                       final AgentNodeExecutionOptions options,
                                                       final String templateId,
                                                       final String nodeId) {

        final var resolvedOptions = options == null ? AgentNodeExecutionOptions.empty() : options;
        final var agentInput = WorkflowAgentInput.<JsonNode>builder()
                .request(inputData)
                .requestMetadata(nodeScopedMetadata(resolvedOptions.getRequestMetadata(), templateId, nodeId))
                .facts(resolvedOptions.getFacts())
                .oldMessages(resolvedOptions.getOldMessages())
                .build();
        try {
            return agent.executeAsync(agentInput).get();
        }
        catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw WorkflowException.propagate(WorkflowErrorType.AGENT_EXECUTION_FAILURE,
                                              e,
                                              "Agent execution interrupted");
        }
        catch (final ExecutionException e) {
            throw WorkflowException.propagate(WorkflowErrorType.AGENT_EXECUTION_FAILURE, e, "Agent execution failed");
        }
    }

    private AgentRequestMetadata nodeScopedMetadata(final AgentRequestMetadata metadata,
                                                    final String templateId,
                                                    final String nodeId) {
        if (metadata == null) {
            return null;
        }
        final var sessionId = metadata.getSessionId();
        final var nodeSessionId = sessionId == null || sessionId.isBlank() || templateId == null || nodeId == null
                ? sessionId
                : "%s:%s:%s".formatted(sessionId, templateId, nodeId);
        return AgentRequestMetadata.builder()
                .sessionId(nodeSessionId)
                .runId(metadata.getRunId())
                .userId(metadata.getUserId())
                .customParams(metadata.getCustomParams())
                .usageStats(metadata.getUsageStats())
                .build();
    }

    private AgentRequestMetadata toolScopedMetadata(final AgentRequestMetadata metadata,
                                                    final String toolId) {
        if (metadata == null) {
            return null;
        }
        final var sessionId = metadata.getSessionId();
        final var toolSessionId = sessionId == null || sessionId.isBlank()
                ? sessionId
                : "%s:tool:%s".formatted(sessionId, toolId);
        return AgentRequestMetadata.builder()
                .sessionId(toolSessionId)
                .userId(metadata.getUserId())
                .customParams(metadata.getCustomParams())
                .usageStats(metadata.getUsageStats())
                .build();
    }
}
