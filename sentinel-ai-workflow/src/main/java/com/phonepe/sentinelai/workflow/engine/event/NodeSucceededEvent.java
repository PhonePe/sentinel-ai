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

package com.phonepe.sentinelai.workflow.engine.event;

import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * Emitted when a node completes successfully, carrying its output.
 */
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class NodeSucceededEvent extends WorkflowEvent {

    private final WorkflowNode node;
    private final NodeExecutionData<?> output;

    public NodeSucceededEvent(final WorkflowGraph graph,
                              final WorkflowExecution execution,
                              final WorkflowNode node,
                              final NodeExecutionData<?> output) {
        super(WorkflowEventType.NODE_SUCCEEDED, graph, execution);
        this.node = node;
        this.output = output;
    }

    @Override
    public <T> T accept(final WorkflowEventVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
