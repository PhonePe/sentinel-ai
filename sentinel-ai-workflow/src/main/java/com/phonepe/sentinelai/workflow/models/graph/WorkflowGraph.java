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

package com.phonepe.sentinelai.workflow.models.graph;

import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.List;

/**
 * Represents a workflow definition as a directed node/edge graph (n8n-like model).
 * This is the template/blueprint for workflow executions.
 *
 * @param name        human-readable name
 * @param active      whether this workflow template is active/enabled
 * @param version     version number for tracking template changes
 * @param templateId  unique identifier for this workflow template
 * @param description detailed description of the workflow purpose
 * @param nodes       list of nodes in the workflow graph
 * @param edges       list of edges connecting nodes
 * @param entryNodeId ID of the entry/trigger node where execution starts
 * @param createdAt   creation timestamp
 * @param updatedAt   last update timestamp
 */
@Builder(toBuilder = true)
public record WorkflowGraph(
        @NotBlank String name,
        @NotNull Boolean active,
        Integer version,
        @NotBlank String templateId,
        @NotBlank String description,
        @Valid @NotNull List<WorkflowNode> nodes,
        @Valid @NotNull List<WorkflowEdge> edges,
        @NotEmpty String entryNodeId,
        @NotNull Long createdAt,
        @NotNull Long updatedAt
) {
}
