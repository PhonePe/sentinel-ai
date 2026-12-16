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

package com.phonepe.sentinelai.workflow.models;

import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * Represents a runtime execution instance of a workflow graph.
 * Tracks execution state, current position(s), and audit trail.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowExecution {

    /**
     * Unique execution ID
     */
    @NotBlank
    private String executionId;

    /**
     * Template ID this execution is based on
     */
    @NotBlank
    private String templateId;

    /**
     * Current execution status
     */
    @NotNull
    private ExecutionStatus status;

    /**
     * Execution context with node-isolated data storage.
     * Replaces the shared JsonNode data field to provide proper isolation.
     * Each node's output is stored separately in context.nodeOutputs.
     */
    @Valid
    @NotNull
    private WorkflowExecutionContext context;

    /**
     * Current active node IDs (supports parallel branches)
     */
    private List<String> currentNodeIds;

    /**
     * Audit trail of all node executions
     */
    private List<NodeRunRecord> path;

    /**
     * Execution start time
     */
    @NotNull
    private Date startedAt;

    /**
     * Execution completion/failure time
     */
    private Date finishedAt;

    /**
     * Error message if execution failed
     */
    private String errorMessage;
}
