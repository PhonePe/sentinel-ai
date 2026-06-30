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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.workflow.engine.node.plugins.AgentPluginExecutor;
import com.phonepe.sentinelai.workflow.utils.SerDe;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
public class AgentToolExecutor implements ToolExecutor<AgentToolContext> {

    private static final String REQUEST_FIELD = "request";
    private static final String AGENT_EXECUTE_LOG = "Executing agent {} as tool with arguments: {}";
    private static final String AGENT_EXECUTION_FAILED_LOG = "Agent {} execution failed: {}";
    private static final String AGENT_EXECUTION_ERROR_PREFIX = "Agent execution failed: ";
    private static final String AGENT_EXECUTION_SUCCESS_LOG = "Agent {} execution successful, output: {}";
    private static final String AGENT_TOOL_ERROR_LOG = "Error executing agent {} as tool";
    private static final String AGENT_TOOL_ERROR_PREFIX = "Agent tool execution error: ";

    private final AgentPluginExecutor agentPluginExecutor;

    @Override
    public ExternalTool.ExternalToolResponse execute(final AgentToolContext context, final String arguments) {

        final var agentConfig = context.toolDefinition().getAgentPluginConfig();
        final var toolName = context.toolName();
        try {
            log.debug(AGENT_EXECUTE_LOG, toolName, arguments);

            final var argsNode = SerDe.getMapper().readTree(arguments);
            final var requestNode = argsNode.has(REQUEST_FIELD)
                    ? argsNode.get(REQUEST_FIELD)
                    : argsNode;
            final var output = agentPluginExecutor.execute(agentConfig, requestNode);

            if (!output.isSuccess()) {
                final var error = output.error();
                final var errorMessage = Objects.isNull(error)
                        ? "Agent execution failed"
                        : Objects.requireNonNullElse(error.message(), "Agent execution failed");
                log.error(AGENT_EXECUTION_FAILED_LOG, toolName, errorMessage);
                return new ExternalTool.ExternalToolResponse(
                                                             AGENT_EXECUTION_ERROR_PREFIX + errorMessage,
                                                             ErrorType.TOOL_CALL_TEMPORARY_FAILURE
                );
            }

            final var outputJson = SerDe.getMapper().writeValueAsString(
                                                                        Objects.requireNonNullElseGet(
                                                                                                      output.data(),
                                                                                                      () -> SerDe
                                                                                                              .getMapper()
                                                                                                              .createObjectNode()
                                                                        )
            );
            log.debug(AGENT_EXECUTION_SUCCESS_LOG, toolName, outputJson);

            return new ExternalTool.ExternalToolResponse(
                                                         outputJson,
                                                         ErrorType.SUCCESS
            );

        }
        catch (final Exception e) {
            log.error(AGENT_TOOL_ERROR_LOG, toolName, e);
            return new ExternalTool.ExternalToolResponse(
                                                         AGENT_TOOL_ERROR_PREFIX + Objects.requireNonNullElse(e
                                                                 .getMessage(), "Agent tool execution failed"),
                                                         ErrorType.TOOL_CALL_TEMPORARY_FAILURE
            );
        }
    }
}
