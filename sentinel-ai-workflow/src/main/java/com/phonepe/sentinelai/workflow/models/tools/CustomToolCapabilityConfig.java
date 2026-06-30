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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Capability configuration for client-provided custom tools.
 * <p>
 * When an agent's capability list contains an entry of type {@code CUSTOM}, the engine
 * builds a toolbox from the {@code tools} list by routing each {@link CustomToolDefinition}
 * to the matching {@code CustomToolHandler} (looked up by
 * {@link CustomToolDefinition#getCustomType()}).
 *
 * @param tools list of custom tool definitions to expose to the agent
 */
public record CustomToolCapabilityConfig(
        @Valid @NotNull List<CustomToolDefinition> tools
) implements AgentCapabilityConfig {

    @Override
    public AgentCapabilityType getType() {

        return AgentCapabilityType.CUSTOM;
    }

    @Override
    public <T> T accept(final AgentCapabilityVisitor<T> visitor) {

        return visitor.visit(this);
    }
}
