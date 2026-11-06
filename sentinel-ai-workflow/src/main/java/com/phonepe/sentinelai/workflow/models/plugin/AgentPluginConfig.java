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

package com.phonepe.sentinelai.workflow.models.plugin;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.List;

/**
 * Configuration for an agent — used both as an inline definition embedded in a tool,
 * and as the registered agent model held in the agent registry.
 * <p>
 * Intentionally does NOT contain {@code bodyTemplate}:
 * {@code bodyTemplate} is a workflow-execution concern that lives on
 * {@link com.phonepe.sentinelai.workflow.models.node.AgentNode}.
 *
 * @param id                 stable unique identifier used as the cache key (UUID set by the UI)
 * @param version            optional client-managed cache version; update it whenever the plugin changes
 * @param prompt             system prompt for the agent
 * @param description        description of what the agent does (LLM context)
 * @param inputSchema        input schema for the agent (optional, defaults to String)
 * @param outputSchema       output schema for the agent (optional, defaults to String)
 * @param capabilities       capabilities (tools) available to the agent
 * @param modelConfiguration model configuration
 */
@Builder(toBuilder = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public record AgentPluginConfig(
        @NotBlank String id,
        String version,
        @NotBlank String prompt,
        String description,
        JsonNode inputSchema,
        JsonNode outputSchema,
        @Valid List<AgentCapabilityConfig> capabilities,
        @Valid @NotNull ModelConfig modelConfiguration
) implements WorkflowPluginConfig {

    @Override
    @JsonIgnore
    public PluginType getType() {

        return PluginType.AGENT;
    }
}
