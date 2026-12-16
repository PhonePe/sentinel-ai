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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.WorkflowEngine;
import com.phonepe.sentinelai.workflow.engine.WaitForInputException;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowEvent;
import com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeHandler;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.edge.ConditionExpression;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.CustomNode;
import com.phonepe.sentinelai.workflow.models.node.CustomNodeConfig;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;
import com.phonepe.sentinelai.workflow.models.node.NodeRunStatus;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exercises the real engine, validator and bounded BFS together, including lifecycle events.
 */
class WorkflowLifecycleTest {

    private static WorkflowNode custom(final String id) {
        final var config = new CustomNodeConfig() {
        };
        config.setConfigType("test");
        return CustomNode.builder().id(id).type(NodeType.CUSTOM).config(config).build();
    }

    private static WorkflowEdge edge(final String from, final String to) {
        return WorkflowEdge.builder().fromNodeId(from).toNodeId(to).build();
    }

    private static List<String> eventNames(final List<WorkflowEvent> events) {
        return events.stream().map(event -> event.getClass().getSimpleName()).toList();
    }

    private static WorkflowGraph graph(final List<WorkflowNode> nodes, final List<WorkflowEdge> edges) {
        return WorkflowGraph.builder().templateId("lifecycle").name("Lifecycle").description("Test graph")
                .active(true).entryNodeId(nodes.get(0).getId()).nodes(nodes).edges(edges)
                .createdAt(0L).updatedAt(0L).build();
    }

    private static NodeExecutionData<?> input() {
        return NodeExecutionData.builder().data(JsonUtils.createMapper().createObjectNode()).build();
    }

    private static WorkflowNode transform(final String id) {
        return TransformNode.builder().id(id).type(NodeType.TRANSFORM)
                .bodyTemplate(HandlebarsTemplate.builder().template("{\"ok\":true}").build()).build();
    }

    @Test
    void shouldEnforceExactLoopTraversalLimit() {
        final var events = new ArrayList<WorkflowEvent>();
        final var engine = WorkflowEngine.builder().addEventConsumer(events::add).build();
        final var loop = WorkflowEdge.builder().id("retry").fromNodeId("start").toNodeId("start")
                .maxIterations(2).build();

        final var result = engine.execute(graph(List.of(transform("start")), List.of(loop)), input());

        assertEquals(ExecutionStatus.MAX_ITERATIONS_REACHED, result.getStatus());
        assertEquals(3, result.getPath().size());
        assertEquals(2, result.getContext().getEdgeIterationCounts().get("retry"));
        assertNotNull(result.getFinishedAt());
        assertEquals("WorkflowMaxIterationsReachedEvent", eventNames(events).get(events.size() - 1));
    }

    @Test
    void shouldFollowAllMatchingBranchesInPriorityOrderAndDeduplicateJoin() {
        final var engine = WorkflowEngine.builder().build();
        final var left = edge("start", "left");
        left.setPriority(2);
        final var right = edge("start", "right");
        right.setPriority(1);

        final var result = engine.execute(
                                          graph(List.of(transform("start"),
                                                        transform("left"),
                                                        transform("right"),
                                                        transform("join")),
                                                List.of(left, right, edge("left", "join"), edge("right", "join"))),
                                          input());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertEquals(List.of("start", "right", "left", "join"),
                     result.getPath().stream().map(NodeRunRecord::nodeId).toList());
    }

    @Test
    void shouldPublishOrderedSuccessEventsAndTerminalState() {
        final var events = new ArrayList<WorkflowEvent>();
        final var engine = WorkflowEngine.builder().addEventConsumer(events::add).build();

        final var result = engine.execute(graph(List.of(transform("start")), List.of()), input());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertEquals(result.getStatus(), result.getContext().getStatus());
        assertNotNull(result.getFinishedAt());
        assertTrue(result.getCurrentNodeIds().isEmpty());
        assertEquals(List.of(NodeRunStatus.SUCCESS), result.getPath().stream().map(NodeRunRecord::status).toList());
        assertEquals(List.of("WorkflowStartedEvent",
                             "NodeStartedEvent",
                             "NodeSucceededEvent",
                             "WorkflowCompletedEvent"), eventNames(events));
    }

    @Test
    void shouldRejectInvalidGraphBeforePublishingStartedEvent() {
        final var events = new ArrayList<WorkflowEvent>();
        final var engine = WorkflowEngine.builder().addEventConsumer(events::add).build();
        final var invalid = graph(List.of(transform("start")), List.of(edge("start", "missing")));

        assertThrows(WorkflowException.class, () -> engine.execute(invalid, input()));
        assertTrue(events.isEmpty());
    }

    @Test
    void shouldRejectResumeOfCompletedExecution() {
        final var engine = WorkflowEngine.builder().build();
        final var graph = graph(List.of(transform("start")), List.of());
        final var result = engine.execute(graph, input());

        final var error = assertThrows(WorkflowException.class, () -> engine.resume(result, graph, null));

        assertEquals(WorkflowErrorType.INVALID_INPUT, error.getErrorType());
        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
    }

    @Test
    void shouldResumeUsingInjectedDataWithoutExecutingPausedNodeAgain() {
        final var handler = mock(CustomNodeHandler.class);
        when(handler.getCustomType()).thenReturn("test");
        when(handler.execute(any())).thenThrow(new WaitForInputException());
        final var events = new ArrayList<WorkflowEvent>();
        final var engine = WorkflowEngine.builder().addCustomNodeHandler(handler).addEventConsumer(events::add).build();
        final var next = edge("wait", "approved");
        next.setCondition(new ConditionExpression(ExpressionLanguage.HOPE_LANG,
                                                  "\"$.execution.customData.decision\" == \"approved\""));
        final var graph = graph(List.of(custom("wait"), transform("approved")), List.of(next));

        final var paused = engine.execute(graph, input());

        assertEquals(ExecutionStatus.PAUSED, paused.getStatus());
        assertNull(paused.getFinishedAt());
        assertEquals(List.of("wait"), paused.getCurrentNodeIds());
        assertEquals(NodeRunStatus.PAUSED, paused.getPath().get(0).status());
        assertEquals(List.of("WorkflowStartedEvent", "NodeStartedEvent", "WorkflowPausedEvent"), eventNames(events));

        final var resumed = engine.resume(paused,
                                          graph,
                                          Map.of("decision",
                                                 JsonUtils.createMapper().getNodeFactory().textNode("approved")));

        assertSame(paused, resumed);
        assertEquals(ExecutionStatus.COMPLETED, resumed.getStatus());
        assertTrue(resumed.getContext().getNodeOutputs().containsKey("approved"));
        verify(handler, times(1)).execute(any());
        assertEquals(List.of("WorkflowStartedEvent",
                             "NodeStartedEvent",
                             "WorkflowPausedEvent",
                             "WorkflowResumedEvent",
                             "NodeStartedEvent",
                             "NodeSucceededEvent",
                             "WorkflowCompletedEvent"), eventNames(events));
    }

    @Test
    void shouldStopAtFailedNodeAndPublishFailureEvents() {
        final var handler = mock(CustomNodeHandler.class);
        when(handler.getCustomType()).thenReturn("test");
        when(handler.execute(any())).thenThrow(new IllegalStateException("dependency unavailable"));
        final var events = new ArrayList<WorkflowEvent>();
        final var engine = WorkflowEngine.builder().addCustomNodeHandler(handler).addEventConsumer(events::add).build();

        final var result = engine.execute(
                                          graph(List.of(custom("start"), transform("next")),
                                                List.of(edge("start", "next"))),
                                          input());

        assertEquals(ExecutionStatus.FAILED, result.getStatus());
        assertEquals(result.getStatus(), result.getContext().getStatus());
        assertNotNull(result.getFinishedAt());
        assertTrue(result.getErrorMessage().contains("dependency unavailable"));
        assertFalse(result.getContext().getNodeOutputs().containsKey("next"));
        assertEquals(NodeRunStatus.FAILED, result.getPath().get(0).status());
        assertEquals(List.of("WorkflowStartedEvent", "NodeStartedEvent", "NodeFailedEvent", "WorkflowFailedEvent"),
                     eventNames(events));
    }
}
