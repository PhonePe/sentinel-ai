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

package com.phonepe.sentinelai.workflow.models.tools;

import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Agent tool definition for agent-as-tool capabilities.
 * Extends {@link BaseToolDefinition} with agent-specific configuration.
 * <p>
 * Uses composition: Contains an AgentConfig for agent-related settings.
 * <p>
 * Structure (inherited from BaseToolDefinition):
 * - name, description: Tool metadata for parent agents
 * - parameters: Parameter definitions for JSON schema generation
 * <p>
 * Agent-specific:
 * - agentConfig: Agent configuration (prompt, model, capabilities, etc.)
 * <p>
 * This design mirrors HttpToolDefinition's approach:
 * - BaseToolDefinition provides common tool metadata
 * - AgentConfig provides the actual agent execution configuration
 * <p>
 * Benefits:
 * - Consistent with HttpToolDefinition structure
 * - Clear separation: tool metadata vs agent configuration
 * - Parameters can override/extend agent's inputSchema for tool calling
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AgentToolDefinition extends BaseToolDefinition {

    /**
     * Agent configuration (prompt, model, capabilities, input/output schema, etc.)
     * <p>
     * This defines how the agent operates when called as a tool.
     * The agent's name and description in agentConfig may be overridden
     * by the tool-level name and description from BaseToolDefinition.
     */
    @Valid
    @NotNull
    private AgentPluginConfig agentPluginConfig;
}
