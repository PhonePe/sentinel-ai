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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

/**
 * Records the execution details of a single node within a workflow execution.
 * Part of the audit trail.
 *
 * @param error             error message if node execution failed
 * @param nodeId            node ID that was executed
 * @param status            node execution status
 * @param nodeName          node name (for readability)
 * @param nodeType          node type
 * @param startedAt         execution start timestamp
 * @param finishedAt        execution finish timestamp
 * @param inputSnapshotRef  optional reference to input snapshot (for debugging/replay).
 *                          Could be S3 key, DB reference, or inline small data.
 * @param outputSnapshotRef optional reference to output snapshot
 */
@Builder
public record NodeRunRecord(
        String error,
        @NotBlank String nodeId,
        NodeRunStatus status,
        String nodeName,
        @NotNull NodeType nodeType,
        @NotNull Long startedAt,
        @NotNull Long finishedAt,
        String inputSnapshotRef,
        String outputSnapshotRef
) {

}
