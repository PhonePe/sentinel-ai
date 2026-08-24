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
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import lombok.RequiredArgsConstructor;

import java.util.concurrent.ExecutionException;

/**
 * Shared execution for agent plugins across nodes and tools.
 */
@RequiredArgsConstructor
public class AgentPluginExecutor extends PluginExecutor<AgentPluginConfig, WorkflowAgentOutput<JsonNode>> {

    private final AgentFactory agentFactory;
    private final TemplateResolverRegistry resolverRegistry;
    private final ObjectMapper mapper;

    @Override
    public WorkflowAgentOutput<JsonNode> execute(final AgentPluginConfig config, final JsonNode inputData) {

        final var agent = agentFactory.<JsonNode, JsonNode>createAgent(config);
        return executeAgent(agent, inputData);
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

        return execute(config, inputData);
    }

    private WorkflowAgentOutput<JsonNode> executeAgent(final WorkflowAgent<JsonNode, JsonNode> agent,
                                                       final JsonNode inputData) {

        final var agentInput = WorkflowAgentInput.<JsonNode>builder()
                .request(inputData)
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
}
