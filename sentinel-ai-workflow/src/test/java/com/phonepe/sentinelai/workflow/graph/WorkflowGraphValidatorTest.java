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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.edge.ConditionExpression;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkflowGraphValidatorTest {

    private final WorkflowGraphValidator validator = new WorkflowGraphValidator();

    private static WorkflowGraph.WorkflowGraphBuilder graphBuilder() {
        return WorkflowGraph.builder()
                .templateId("wf")
                .name("wf")
                .description("d")
                .active(true)
                .createdAt(0L)
                .updatedAt(0L);
    }

    private static WorkflowNode node(final String id) {
        return TransformNode.builder().id(id).type(NodeType.TRANSFORM).build();
    }

    @Test
    void shouldAcceptValidBackEdgeWithMaxIterationsAndId() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("b")))
                .edges(List.of(
                               WorkflowEdge.builder().id("e1").fromNodeId("a").toNodeId("b").build(),
                               WorkflowEdge.builder().id("loop").fromNodeId("b").toNodeId("a").maxIterations(3)
                                       .build()))
                .build();

        assertDoesNotThrow(() -> validator.validate(graph));
    }

    @Test
    void shouldAcceptValidLinearGraph() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("b")))
                .edges(List.of(WorkflowEdge.builder().id("e1").fromNodeId("a").toNodeId("b").build()))
                .build();

        assertDoesNotThrow(() -> validator.validate(graph));
    }

    @Test
    void shouldThrowInvalidInputForBadNodeIdPattern() {
        final var graph = graphBuilder()
                .entryNodeId("Bad_ID")
                .nodes(List.of(node("Bad_ID")))
                .edges(List.of())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.INVALID_INPUT, ex.getErrorType());
    }

    @Test
    void shouldThrowOnDuplicateNodeIds() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("a")))
                .edges(List.of())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenBackEdgeMissingId() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("b")))
                .edges(List.of(
                               WorkflowEdge.builder().id("e1").fromNodeId("a").toNodeId("b").build(),
                               WorkflowEdge.builder().fromNodeId("b").toNodeId("a").maxIterations(3).build()))
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenBackEdgeMissingMaxIterations() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("b")))
                .edges(List.of(
                               WorkflowEdge.builder().id("e1").fromNodeId("a").toNodeId("b").build(),
                               WorkflowEdge.builder().id("e2").fromNodeId("b").toNodeId("a").build()))
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenConditionExpressionInvalid() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a"), node("b")))
                .edges(List.of(WorkflowEdge.builder()
                        .fromNodeId("a")
                        .toNodeId("b")
                        .condition(new ConditionExpression(ExpressionLanguage.HOPE_LANG, "not <> valid"))
                        .build()))
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenEdgeSourceMissing() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a")))
                .edges(List.of(WorkflowEdge.builder().fromNodeId("missing").toNodeId("a").build()))
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenEdgeTargetMissing() {
        final var graph = graphBuilder()
                .entryNodeId("a")
                .nodes(List.of(node("a")))
                .edges(List.of(WorkflowEdge.builder().fromNodeId("a").toNodeId("missing").build()))
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenEntryNodeBlank() {
        final var graph = graphBuilder()
                .entryNodeId(" ")
                .nodes(List.of(node("a")))
                .edges(List.of())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenEntryNodeNotFound() {
        final var graph = graphBuilder()
                .entryNodeId("zzz")
                .nodes(List.of(node("a")))
                .edges(List.of())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenNoNodes() {
        final var graph = graphBuilder().entryNodeId("a").nodes(List.of()).edges(List.of()).build();

        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(graph));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenTemplateNull() {
        final var ex = assertThrows(WorkflowException.class, () -> validator.validate(null));
        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
    }
}
