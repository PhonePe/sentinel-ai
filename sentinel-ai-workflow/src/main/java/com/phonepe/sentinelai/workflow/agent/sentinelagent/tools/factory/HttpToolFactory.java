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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.tools.ExecutableTool;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.core.tools.ToolDefinition;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.JsonSchemaUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.HttpToolContext;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.HttpToolExecutor;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;
import com.phonepe.sentinelai.workflow.models.tools.BaseToolDefinition;
import com.phonepe.sentinelai.workflow.models.tools.HttpCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.HttpToolDefinition;

import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class HttpToolFactory extends BaseToolFactory<HttpToolDefinition> {

    private static final String HTTP_TOOLBOX_SUFFIX = "-http";

    private final HttpToolExecutor httpToolExecutor;
    private final ObjectMapper mapper;

    @Override
    public AgentCapabilityType getCapabilityType() {
        return AgentCapabilityType.HTTP;
    }

    @Override
    public String toolBoxName(final AgentCapabilityConfig config) {
        return ((HttpCapabilityConfig) config).upstream() + HTTP_TOOLBOX_SUFFIX;
    }

    @Override
    protected ExecutableTool buildTool(final BaseToolDefinition toolDef) {

        final var paramSchema = JsonSchemaUtils.buildParameterSchema(toolDef, mapper);
        final var toolDefinition = ToolDefinition.builder()
                .id(toolDef.getId())
                .name(toolDef.getName())
                .description(toolDef.getDescription())
                .contextAware(false)
                .strictSchema(true)
                .build();

        return new ExternalTool(
                                toolDefinition,
                                paramSchema,
                                (toolContext, toolIdParam, arguments) -> httpToolExecutor.execute(
                                                                                                  new HttpToolContext(
                                                                                                                      toolDef,
                                                                                                                      parseInput(mapper,
                                                                                                                                 arguments)))
        );
    }

    @Override
    protected List<HttpToolDefinition> getTools(final AgentCapabilityConfig config) {
        return ((HttpCapabilityConfig) config).tools();
    }
}
