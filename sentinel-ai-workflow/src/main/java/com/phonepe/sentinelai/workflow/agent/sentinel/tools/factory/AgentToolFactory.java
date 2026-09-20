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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.tools.ExecutableTool;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.tools.ToolDefinition;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.JsonSchemaUtils;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.AgentToolContext;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.AgentToolExecutor;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolDefinition;
import com.phonepe.sentinelai.workflow.models.tools.BaseToolDefinition;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
public class AgentToolFactory extends BaseToolFactory<AgentToolDefinition> {

    private static final String AGENT_TOOLS_NAME = "agent-tools";
    private static final String TOOL_CREATE_LOG = "Creating agent tool: {} (id: {})";
    private static final String TOOL_DESCRIPTION_PREFIX = "Call the ";
    private static final String PARAM_SCHEMA_DESCRIPTION_SUFFIX = " agent";

    private final AgentToolExecutor agentToolExecutor;
    private final ObjectMapper mapper;

    @Override
    public AgentCapabilityType getCapabilityType() {
        return AgentCapabilityType.AGENT;
    }

    @Override
    public String toolBoxName(final AgentCapabilityConfig config) {
        return AGENT_TOOLS_NAME;
    }

    @Override
    protected ExecutableTool buildTool(final BaseToolDefinition toolDef) {

        log.info(TOOL_CREATE_LOG, toolDef.getName(), toolDef.getId());
        final var agentToolDefinition = (AgentToolDefinition) toolDef;
        final var toolName = toolDef.getName();
        final var toolId = toolDef.getId();
        final var paramSchema = JsonSchemaUtils.buildParameterSchema(toolDef, mapper);
        final var effectiveDescription = Objects.requireNonNullElseGet(
                                                                       toolDef.getDescription(),
                                                                       () -> TOOL_DESCRIPTION_PREFIX + toolName
                                                                               + PARAM_SCHEMA_DESCRIPTION_SUFFIX
        );
        final var toolDefinition = ToolDefinition.builder()
                .id(toolId)
                .name(toolName)
                .description(effectiveDescription)
                .contextAware(false)
                .strictSchema(true)
                .build();

        return new ExternalTool(
                                toolDefinition,
                                paramSchema,
                                (toolContext, toolIdParam, arguments) -> agentToolExecutor.execute(
                                                                                                   new AgentToolContext(
                                                                                                                        agentToolDefinition,
                                                                                                                        parseInput(mapper,
                                                                                                                                   arguments),
                                                                                                                        toolContext))
        );
    }

    @Override
    protected List<AgentToolDefinition> getTools(final AgentCapabilityConfig config) {
        return ((AgentToolCapabilityConfig) config).tools();
    }
}
