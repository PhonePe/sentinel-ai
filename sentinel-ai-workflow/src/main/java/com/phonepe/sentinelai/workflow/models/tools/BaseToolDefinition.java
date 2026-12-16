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

import com.phonepe.sentinelai.workflow.models.BaseGraphComponent;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Map;

/**
 * Base class for tool definitions.
 * Contains common fields shared by all tool types (HTTP tools, Agent tools, etc.)
 * <p>
 * Structure:
 * - name: Tool name for identification by agents
 * - description: Tool description for agent understanding
 * - parameters: Parameter definitions for JSON schema generation
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public abstract class BaseToolDefinition extends BaseGraphComponent {
    /**
     * Unique tool identifier used as the cache key and Sentinel tool ID.
     * Must be unique across all tools configured for an agent.
     */
    @NotBlank
    private String id;

    /**
     * Tool name (required) - used by agents to identify and call this tool
     */
    @NotBlank
    private String name;

    /**
     * Tool description - helps agents understand what this tool does
     */
    @NotBlank
    private String description;

    /**
     * Parameter definitions for JSON schema generation.
     * Key: parameter name.
     * Value: parameter metadata (type, description, required).
     * <p>
     * Used to:
     * <ul>
     * <li>Generate JSON schema for LLM function calling</li>
     * <li>Validate tool inputs at runtime</li>
     * </ul>
     */
    private Map<String, ToolParameter> parameters;
}
