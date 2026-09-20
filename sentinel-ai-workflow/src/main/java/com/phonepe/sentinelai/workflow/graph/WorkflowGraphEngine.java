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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.engine.WaitForInputException;
import com.phonepe.sentinelai.workflow.engine.event.NodeFailedEvent;
import com.phonepe.sentinelai.workflow.engine.event.NodeStartedEvent;
import com.phonepe.sentinelai.workflow.engine.event.NodeSucceededEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowCompletedEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowEventBus;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowFailedEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowMaxIterationsReachedEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowPausedEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowResumedEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowStartedEvent;
import com.phonepe.sentinelai.workflow.engine.expression.BooleanEvaluatorRegistry;
import com.phonepe.sentinelai.workflow.engine.node.executors.NodeExecutorRegistry;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.utils.WorkflowExecutionContextUtils;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.graph.traversal.TraversalOutcome;
import com.phonepe.sentinelai.workflow.graph.traversal.TraversalStrategy;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;
import com.phonepe.sentinelai.workflow.models.node.NodeRunStatus;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;
import com.phonepe.sentinelai.workflow.models.options.NodeExecutionOptions;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Core workflow execution engine, completely decoupled from storage.
 * <p>
 * All observable state changes are published as {@link com.phonepe.sentinelai.workflow.engine.event.WorkflowEvent}s
 * through the {@link WorkflowEventBus}. Consumers connect to the bus for persistence, auditing,
 * metrics, tracing, or event streaming. Library clients also receive the final
 * {@link WorkflowExecution} from {@link #execute(WorkflowGraph, NodeExecutionData)}.
 * <p>
 * <h3>Control flow</h3>
 * The engine drives the run; a pluggable {@link TraversalStrategy} performs the graph walk and returns
 * a {@link TraversalOutcome}. The strategy never mutates lifecycle state or dispatches events — the
 * engine interprets the outcome and owns every state transition and event. Flow is one-directional:
 * engine → strategy → outcome → engine.
 */
@Slf4j
@RequiredArgsConstructor
public class WorkflowGraphEngine {

    private static final String INPUT_NODE_ID = "__input__";
    private static final String NODE_FAILED_PREFIX = "Node failed: ";
    private static final String EXECUTING_NODE_LOG = "Executing node: {} (type: {})";
    private static final String MISSING_EXECUTOR_PREFIX = "No executor for node type: ";
    private static final String NODE_EXECUTION_FAILED_LOG = "Node execution failed: {}";
    private static final String WORKFLOW_EXECUTION_FAILED_LOG = "Workflow execution failed: {}";

    private final NodeExecutorRegistry executorRegistry;
    private final WorkflowGraphValidator validator;
    private final BooleanEvaluatorRegistry booleanEvaluatorRegistry;
    private final WorkflowEventBus eventBus;
    private final TraversalStrategy traversalStrategy;
    private final ObjectMapper mapper;

    /**
     * Execute a workflow graph with the given initial data.
     * <p>
     * The returned {@link WorkflowExecution} reflects the terminal state once the method returns. All
     * state changes are published to the {@link WorkflowEventBus}.
     *
     * @param template    the workflow graph to execute
     * @param initialData initial node data made available to the first node; callers may populate
     *                    metadata alongside the JSON payload
     * @return the completed (or failed / paused) execution record
     */
    public WorkflowExecution execute(final WorkflowGraph template, final NodeExecutionData<?> initialData) {
        return execute(template, initialData, Map.of());
    }

    /**
     * Execute a workflow graph with initial data and optional agent context.
     *
     * @param template    the workflow graph to execute
     * @param initialData initial node data
     * @param nodeOptions runtime options indexed by node ID
     * @return the completed (or failed / paused) execution record
     */
    public WorkflowExecution execute(final WorkflowGraph template,
                                     final NodeExecutionData<?> initialData,
                                     final Map<String, NodeExecutionOptions> nodeOptions) {
        validator.validate(template);

        final var executionId = UUID.randomUUID().toString();
        final var context = WorkflowExecutionContext.builder()
                .executionId(executionId)
                .status(ExecutionStatus.RUNNING)
                .nodeOutputs(new HashMap<>())
                .workflowData(new HashMap<>())
                .nodeOptions(new HashMap<>(Objects.requireNonNullElseGet(nodeOptions, Map::of)))
                .templateId(template.templateId())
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

        eventBus.notify(new WorkflowStartedEvent(template, execution));

        drive(execution, template, false);

        return execution;
    }

    /**
     * Resume a {@code PAUSED} execution.
     * <p>
     * The caller provides {@code resumeData} which is merged into
     * {@code execution.context.workflowData} so that edge conditions can reference the injected
     * external data. The engine does <strong>not</strong> re-run the paused node: it re-evaluates the
     * outgoing edges of the paused node(s) and continues traversal from the matched next nodes.
     *
     * @param execution  the paused execution (loaded from store or in-memory)
     * @param template   the workflow graph definition
     * @param resumeData external data to inject; merged into {@code workflowData} (nullable)
     * @return the execution in its new terminal/running state
     */
    public WorkflowExecution resume(final WorkflowExecution execution,
                                    final WorkflowGraph template,
                                    final Map<String, JsonNode> resumeData) {

        if (!ExecutionStatus.PAUSED.equals(execution.getStatus())) {
            throw WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                          "Cannot resume: execution is not in PAUSED state (current: "
                                                  + execution.getStatus() + ")");
        }

        if (Objects.nonNull(resumeData)) {
            execution.getContext().getWorkflowData().putAll(resumeData);
        }

        setStatus(execution, ExecutionStatus.RUNNING);

        eventBus.notify(new WorkflowResumedEvent(template, execution));

        // Skip re-execution of the paused node(s); only re-evaluate their outgoing edges.
        drive(execution, template, true);

        return execution;
    }

    /**
     * Evaluate an edge's condition against the current execution context. Package-private so
     * {@link EngineTraversalContext} can reuse it when matching outgoing edges.
     */
    boolean edgeMatches(final WorkflowEdge edge, final WorkflowExecutionContext context) {

        if (Objects.isNull(edge.getCondition())
                || StringUtils.isBlank(edge.getCondition().expression())) {
            return true;
        }

        final var evaluationContext = WorkflowExecutionContextUtils.buildEvaluationContext(context, mapper);
        final var evaluator = booleanEvaluatorRegistry
                .getEvaluator(edge.getCondition().expressionLanguage());
        return evaluator.evaluate(edge.getCondition().expression(), evaluationContext);
    }

    /**
     * Execute a single node: dispatch to its
     * {@link com.phonepe.sentinelai.workflow.engine.node.executors.NodeExecutor},
     * store the output, and emit node-level events. A {@link WaitForInputException} yields a
     * {@code PAUSED} record; any other failure yields a {@code FAILED} record. Does not mutate execution
     * status or the path — those are traversal concerns.
     * <p>
     * Package-private so {@link EngineTraversalContext} can invoke it.
     */
    NodeRunRecord runNode(final WorkflowNode node,
                          final WorkflowGraph template,
                          final WorkflowExecution execution) {
        final var startTime = System.currentTimeMillis();

        try {
            log.info(EXECUTING_NODE_LOG, node.getId(), node.getType());
            eventBus.notify(new NodeStartedEvent(template, execution, node));

            final var executor = executorRegistry.getExecutor(node.getType())
                    .orElseThrow(() -> WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                                               MISSING_EXECUTOR_PREFIX + node.getType()));

            final var context = NodeExecutionContext.builder()
                    .node(node)
                    .executionContext(execution.getContext())
                    .build();

            final var output = executor.execute(context);
            execution.getContext().getNodeOutputs().put(node.getId(), output);

            eventBus.notify(new NodeSucceededEvent(template, execution, node, output));

            return NodeRunRecord.builder()
                    .nodeId(node.getId())
                    .nodeName(node.getDisplayName())
                    .nodeType(node.getType())
                    .startedAt(startTime)
                    .finishedAt(System.currentTimeMillis())
                    .status(NodeRunStatus.SUCCESS)
                    .build();

        }
        catch (final WaitForInputException e) {
            // Intentional pause — do NOT mark as FAILED.
            log.info("Node {} paused, waiting for external input", node.getId());

            return NodeRunRecord.builder()
                    .nodeId(node.getId())
                    .nodeName(node.getDisplayName())
                    .nodeType(node.getType())
                    .startedAt(startTime)
                    .finishedAt(System.currentTimeMillis())
                    .status(NodeRunStatus.PAUSED)
                    .build();
        }
        catch (final Exception e) {
            log.error(NODE_EXECUTION_FAILED_LOG, node.getId(), e);
            eventBus.notify(new NodeFailedEvent(template, execution, node, e));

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
     * Translate a strategy's {@link TraversalOutcome} into the terminal execution state and the
     * corresponding lifecycle event. This is the single place that owns terminal transitions.
     */
    private void applyOutcome(final WorkflowExecution execution,
                              final WorkflowGraph template,
                              final TraversalOutcome outcome) {
        switch (outcome.reason()) {
            case COMPLETED -> {
                setStatus(execution, ExecutionStatus.COMPLETED);
                execution.setFinishedAt(new Date());
                eventBus.notify(new WorkflowCompletedEvent(template, execution));
            }
            case MAX_ITERATIONS_REACHED -> {
                setStatus(execution, ExecutionStatus.MAX_ITERATIONS_REACHED);
                execution.setFinishedAt(new Date());
                eventBus.notify(new WorkflowMaxIterationsReachedEvent(template, execution));
            }
            case PAUSED -> {
                // Strategy has already parked currentNodeIds on the paused node.
                setStatus(execution, ExecutionStatus.PAUSED);
                eventBus.notify(new WorkflowPausedEvent(template, execution));
            }
            case FAILED -> {
                final var runRecord = outcome.failedRecord();
                setStatus(execution, ExecutionStatus.FAILED);
                execution.setErrorMessage(NODE_FAILED_PREFIX + outcome.nodeId() + " - "
                        + (runRecord == null ? "unknown" : runRecord.error()));
                execution.setFinishedAt(new Date());
                final var cause = WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                                          Objects.requireNonNullElse(
                                                                                     runRecord == null ? null
                                                                                             : runRecord.error(),
                                                                                     "Unknown error"));
                eventBus.notify(new WorkflowFailedEvent(template, execution, cause));
            }
            default -> throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                                     "Unhandled traversal outcome: " + outcome.reason());
        }
    }

    /**
     * Drive one traversal pass: run the strategy, then interpret its {@link TraversalOutcome} into a
     * terminal state transition and lifecycle event. Any uncaught error aborts the run as FAILED.
     */
    private void drive(final WorkflowExecution execution,
                       final WorkflowGraph template,
                       final boolean skipInitialExecution) {
        try {
            final var nodeMap = template.nodes().stream()
                    .collect(Collectors.toMap(WorkflowNode::getId, Function.identity()));
            final var edgesBySource = template.edges().stream()
                    .collect(Collectors.groupingBy(WorkflowEdge::getFromNodeId));

            final var context = new EngineTraversalContext(this, execution, template, nodeMap, edgesBySource);
            final var outcome = traversalStrategy.traverse(context, skipInitialExecution);

            applyOutcome(execution, template, outcome);
        }
        catch (final Exception e) {
            log.error(WORKFLOW_EXECUTION_FAILED_LOG, execution.getExecutionId(), e);
            setStatus(execution, ExecutionStatus.FAILED);
            execution.setErrorMessage(e.getMessage());
            execution.setFinishedAt(new Date());
            eventBus.notify(new WorkflowFailedEvent(template, execution, e));
        }
    }

    private void setStatus(final WorkflowExecution execution, final ExecutionStatus status) {
        execution.setStatus(status);
        execution.getContext().setStatus(status);
    }
}
