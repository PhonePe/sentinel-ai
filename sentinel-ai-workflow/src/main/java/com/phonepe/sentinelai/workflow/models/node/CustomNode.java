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

package com.phonepe.sentinelai.workflow.models.node;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Workflow node backed by a client-provided
 * {@link com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeHandler}.
 * <p>
 * Client-specific settings live in {@link CustomNodeConfig}, whose {@code configType} selects
 * both the concrete config subtype and the handler that executes this node.
 * <p>
 * JSON example:
 * <pre>{@code
 * {"type": "CUSTOM", "id": "notify", "config": {"configType": "slack-notify", "channel": "#alerts"}}
 * }</pre>
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CustomNode extends WorkflowNode {

    /**
     * Client-defined configuration for this node.
     */
    @Valid
    @NotNull
    private CustomNodeConfig config;
}
