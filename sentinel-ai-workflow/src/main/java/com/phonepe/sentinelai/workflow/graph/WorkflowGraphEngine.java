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

package com.phonepe.sentinelai.workflow.graph;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.engine.expression.BooleanEvaluatorRegistry;
import com.phonepe.sentinelai.workflow.engine.listener.WorkflowExecutionListener;
import com.phonepe.sentinelai.workflow.engine.node.executors.NodeExecutorRegistry;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.utils.WorkflowExecutionContextUtils;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;
import com.phonepe.sentinelai.workflow.models.node.NodeRunStatus;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Core workflow execution engine, completely decoupled from storage.
 * <p>
 * All persistence is handled by registered {@link WorkflowExecutionListener} implementations. Library
 * clients receive the final {@link WorkflowExecution} from {@link #execute(WorkflowGraph, NodeExecutionData)}
 * and handle persistence themselves, or register a custom listener.
 */
@Slf4j
@RequiredArgsConstructor
public class WorkflowGraphEngine {

    private static final String INPUT_NODE_ID = "__input__";
    private static final String NODE_NOT_FOUND_PREFIX = "Node not found: ";
    private static final String NODE_FAILED_PREFIX = "Node failed: ";
    private static final String EXECUTING_NODE_LOG = "Executing node: {} (type: {})";
    private static final String MISSING_EXECUTOR_PREFIX = "No executor for node type: ";
    private static final String NODE_EXECUTION_FAILED_LOG = "Node execution failed: {}";
    private static final String LISTENER_FAILED_LOG = "Workflow execution listener failed: {}";
    private static final String WORKFLOW_EXECUTION_FAILED_LOG = "Workflow execution failed: {}";
    private final NodeExecutorRegistry executorRegistry;
    private final WorkflowGraphValidator validator;
    private final BooleanEvaluatorRegistry booleanEvaluatorRegistry;
    private final Set<WorkflowExecutionListener> executionListeners;

    /**
     * Execute a workflow graph with the given initial data.
     * <p>
     * The returned {@link WorkflowExecution} reflects the terminal state once the method returns. All
     * state changes are published to registered {@link WorkflowExecutionListener} implementations, which
     * handle persistence, auditing, or other side effects.
     *
     * @param template    the workflow graph to execute
     * @param initialData initial node data made available to the first node; callers may populate
     *                    metadata alongside the JSON payload
     * @return the completed (or failed) execution record
     */
    public WorkflowExecution execute(final WorkflowGraph template, final NodeExecutionData<?> initialData) {

        validator.validate(template);

        final var executionId = UUID.randomUUID().toString();
        final var context = WorkflowExecutionContext.builder()
                .executionId(executionId)
                .status(ExecutionStatus.RUNNING)
                .nodeOutputs(new HashMap<>())
                .workflowData(new HashMap<>())
                .build();

        context.getNodeOutputs().put(INPUT_NODE_ID, initialData);

        final var execution = WorkflowExecution.builder()
                .executionId(executionId)
                .templateId(Objects.requireNonNullElse(template.templateId(), executionId))
                .status(ExecutionStatus.RUNNING)
                .context(context)
                .currentNodeIds(List.of(template.entryNodeId()))
                .path(new ArrayList<>())
                .startedAt(new Date())
                .build();

        notifyListeners(listener -> listener.onExecutionStarted(template, execution));

        execute(execution, template);

        return execution;
    }

    /**
     * Run the execution loop, catching any top-level failure. In production this should be submitted to a
     * thread pool; kept inline for now.
     */
    void execute(final WorkflowExecution execution, final WorkflowGraph template) {

        try {
            executeWorkflow(execution, template);
        }
        catch (final Exception e) {
            log.error(WORKFLOW_EXECUTION_FAILED_LOG, execution.getExecutionId(), e);
            execution.setStatus(ExecutionStatus.FAILED);
            execution.setErrorMessage(e.getMessage());
            execution.setFinishedAt(new Date());

            notifyListeners(listener -> listener.onExecutionFailed(template, e, execution));
        }
    }

    private boolean evaluateEdgeCondition(final WorkflowEdge edge, final WorkflowExecutionContext context) {

        if (Objects.isNull(edge.getCondition())
                || StringUtils.isBlank(edge.getCondition().expression())) {
            return true;
        }

        final var evaluationContext = WorkflowExecutionContextUtils.buildEvaluationContext(context);
        final var evaluator = booleanEvaluatorRegistry
                .getEvaluator(edge.getCondition().expressionLanguage());
        return evaluator.evaluate(edge.getCondition().expression(), evaluationContext);
    }

    private NodeRunRecord executeNode(final WorkflowNode node, final WorkflowExecution execution) {

        final var startTime = System.currentTimeMillis();

        try {
            log.info(EXECUTING_NODE_LOG, node.getId(), node.getType());
            notifyListeners(listener -> listener.onNodeStarted(node, execution));

            final var executor = executorRegistry.getExecutor(node.getType())
                    .orElseThrow(() -> WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                                               MISSING_EXECUTOR_PREFIX + node.getType()));

            final var context = NodeExecutionContext.builder()
                    .node(node)
                    .executionContext(execution.getContext())
                    .build();

            final var output = executor.execute(context);
            execution.getContext().getNodeOutputs().put(node.getId(), output);

            notifyListeners(listener -> listener.onNodeSucceeded(node, output, execution));

            return NodeRunRecord.builder()
                    .nodeId(node.getId())
                    .nodeName(node.getDisplayName())
                    .nodeType(node.getType())
                    .startedAt(startTime)
                    .finishedAt(System.currentTimeMillis())
                    .status(NodeRunStatus.SUCCESS)
                    .build();

        }
        catch (final Exception e) {
            log.error(NODE_EXECUTION_FAILED_LOG, node.getId(), e);
            notifyListeners(listener -> listener.onNodeFailed(node, e, execution));

            return NodeRunRecord.builder()
                    .nodeId(node.getId())
                    .nodeName(node.getDisplayName())
                    .nodeType(node.getType())
                    .startedAt(startTime)
                    .finishedAt(System.currentTimeMillis())
                    .status(NodeRunStatus.FAILED)
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * Core traversal loop.
     * <p>
     * Separation of concerns — {@code context} on every {@link WorkflowNode} and {@link WorkflowEdge}
     * is <em>pass-through</em> data: it is preserved verbatim across the serialise/deserialise cycle but
     * is <strong>never read or modified</strong> during execution. All logic below operates solely on
     * execution-relevant fields (id, type, config, …).
     */
    private void executeWorkflow(final WorkflowExecution execution, final WorkflowGraph template) {

        final var nodeMap = template.nodes().stream()
                .collect(Collectors.toMap(WorkflowNode::getId, Function.identity()));

        final var edgesBySource = template.edges().stream()
                .collect(Collectors.groupingBy(WorkflowEdge::getFromNodeId));

        while (!execution.getCurrentNodeIds().isEmpty()
                && ExecutionStatus.RUNNING.equals(execution.getStatus())) {

            final var currentNodeIds = new ArrayList<>(execution.getCurrentNodeIds());
            final var nextNodeIds = new ArrayList<String>();

            for (final var nodeId : currentNodeIds) {
                final var node = Optional.ofNullable(nodeMap.get(nodeId))
                        .orElseThrow(() -> WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                                                   NODE_NOT_FOUND_PREFIX + nodeId));

                final var runRecord = executeNode(node, execution);
                execution.getPath().add(runRecord);

                if (NodeRunStatus.FAILED.equals(runRecord.status())) {
                    execution.setStatus(ExecutionStatus.FAILED);
                    execution.setErrorMessage(NODE_FAILED_PREFIX + nodeId + " - " + runRecord.error());

                    notifyListeners(listener -> listener.onExecutionFailed(
                                                                           template,
                                                                           WorkflowException.raise(
                                                                                                   WorkflowErrorType.INTERNAL_ERROR,
                                                                                                   Objects.requireNonNullElse(runRecord
                                                                                                           .error(),
                                                                                                                              "Unknown error")),
                                                                           execution));
                    return;
                }

                final var outgoingEdges = edgesBySource.getOrDefault(nodeId, List.of());
                final var matchedEdges = outgoingEdges.stream()
                        .filter(edge -> evaluateEdgeCondition(edge, execution.getContext()))
                        .sorted(Comparator.comparing(WorkflowEdge::getPriority))
                        .toList();

                nextNodeIds.addAll(matchedEdges.stream()
                        .map(WorkflowEdge::getToNodeId)
                        .distinct()
                        .toList());
            }

            execution.setCurrentNodeIds(nextNodeIds);
        }

        if (execution.getCurrentNodeIds().isEmpty()
                && ExecutionStatus.RUNNING.equals(execution.getStatus())) {
            execution.setStatus(ExecutionStatus.COMPLETED);
            execution.setFinishedAt(new Date());

            notifyListeners(listener -> listener.onExecutionCompleted(template, execution));
        }
    }

    private void notifyListeners(final Consumer<WorkflowExecutionListener> action) {

        for (final var listener : executionListeners) {
            try {
                action.accept(listener);
            }
            catch (final Exception e) {
                log.warn(LISTENER_FAILED_LOG, listener.getClass().getSimpleName(), e);
            }
        }
    }
}
