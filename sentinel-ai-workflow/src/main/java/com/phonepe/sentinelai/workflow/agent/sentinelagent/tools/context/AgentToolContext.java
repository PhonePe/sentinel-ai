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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context;

import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.workflow.models.tools.AgentToolDefinition;

/**
 * Context for agent tool execution.
 * Contains the AgentToolDefinition which includes both tool metadata and agent configuration.
 */
public record AgentToolContext(
        AgentToolDefinition toolDefinition,
        JsonNode inputData,
        AgentRunContext<?> parentRunContext
) implements ToolExecutionContext {

    @Override
    public String toolId() {
        return toolDefinition.getId();
    }

    /**
     * Get the tool name (from BaseToolDefinition)
     */
    public String toolName() {
        return toolDefinition.getName();
    }

    /**
     * Get the tool description (from BaseToolDefinition)
     */
    public String toolDescription() {
        return toolDefinition.getDescription();
    }
}
