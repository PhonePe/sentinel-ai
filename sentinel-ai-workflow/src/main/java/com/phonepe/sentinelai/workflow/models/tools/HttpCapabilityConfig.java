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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Configuration for HTTP tool capabilities.
 * Used for inline HTTP tool definitions.
 *
 * @param upstream upstream name for identification (defaults to "inline-http")
 * @param tools    list of HTTP tool definitions
 */
public record HttpCapabilityConfig(
        @NotBlank String upstream,
        @Valid @NotNull List<HttpToolDefinition> tools
) implements AgentCapabilityConfig {

    @Override
    public AgentCapabilityType getType() {

        return AgentCapabilityType.HTTP;
    }

    @Override
    public <T> T accept(final AgentCapabilityVisitor<T> visitor) {

        return visitor.visit(this);
    }
}
