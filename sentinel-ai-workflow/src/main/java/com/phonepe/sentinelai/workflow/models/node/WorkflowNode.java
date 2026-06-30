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

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import com.phonepe.sentinelai.workflow.models.BaseGraphComponent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Abstract base class for all workflow nodes.
 * <p>
 * Extends {@link BaseGraphComponent} which provides:
 * <ul>
 * <li>{@code id} — user-configurable slug (e.g. {@code get_user_data}) that uniquely
 * identifies this node within the workflow. Must match {@code ^[a-z0-9_-]+$}.
 * The UI auto-generates a suggested slug from {@code displayName} but users can
 * override it.</li>
 * <li>{@code displayName} — optional human-readable label shown on the canvas.
 * Falls back to the node {@code type} when left blank.</li>
 * <li>{@code context} — extensible map of consumer-specific data objects
 * (e.g., canvas position and width)</li>
 * </ul>
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type", visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = AgentNode.class, name = "AGENT"),
        @JsonSubTypes.Type(value = HttpNode.class, name = "HTTP"),
        @JsonSubTypes.Type(value = TransformNode.class, name = "TRANSFORM"),
        @JsonSubTypes.Type(value = CustomNode.class, name = "CUSTOM")
})
public abstract class WorkflowNode extends BaseGraphComponent {

    /**
     * User-configurable slug that uniquely identifies this node within the workflow.
     * Used in JMESPath/HopeLang expressions to reference node outputs
     * (e.g. {@code node.get_user_data.json.body}).
     * Must be lowercase alphanumeric with hyphens or underscores.
     */
    @NotBlank
    @Pattern(regexp = "^[a-z0-9_-]+$", message = "Node ID must be lowercase alphanumeric with hyphens or underscores")
    private String id;

    /**
     * Node type discriminator.
     */
    @NotNull
    private NodeType type;

    /**
     * Node description.
     */
    private String description;

    /**
     * Human-readable label shown on the canvas.
     * Optional — the UI auto-populates this with "Agent 1", "HTTP Request 2", etc.
     * Max 100 characters.
     */
    @Size(max = 100)
    private String displayName;
}
