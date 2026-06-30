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

package com.phonepe.sentinelai.workflow.engine.listener;

import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

/**
 * Listener hooks for workflow and node execution events. All methods are no-op by default; consumers
 * register listeners for persistence, logging, metrics, tracing, or event streaming.
 */
public interface WorkflowExecutionListener {

    default void onExecutionCompleted(final WorkflowGraph graph, final WorkflowExecution execution) {
    }

    default void onExecutionFailed(
                                   final WorkflowGraph graph,
                                   final Exception exception,
                                   final WorkflowExecution execution) {
    }

    default void onExecutionStarted(final WorkflowGraph graph, final WorkflowExecution execution) {
    }

    default void onNodeFailed(
                              final WorkflowNode node,
                              final Exception exception,
                              final WorkflowExecution execution) {
    }

    default void onNodeStarted(final WorkflowNode node, final WorkflowExecution execution) {
    }

    default void onNodeSucceeded(
                                 final WorkflowNode node,
                                 final NodeExecutionData<?> output,
                                 final WorkflowExecution execution) {
    }
}
