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

package com.phonepe.sentinelai.workflow.engine.node.executors;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.template.HandlebarsTemplateResolver;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransformNodeExecutorTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final TemplateResolverRegistry resolverRegistry = new TemplateResolverRegistry(
                                                                                           Set.of(new HandlebarsTemplateResolver(new HandleBarsService(MAPPER),
                                                                                                                                 MAPPER)));
    private final TransformNodeExecutor executor = new TransformNodeExecutor(resolverRegistry, MAPPER);

    private static NodeExecutionContext contextFor(final TransformNode node) {
        return NodeExecutionContext.builder()
                .node(node)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();
    }

    @Test
    void shouldReportNodeType() {
        assertEquals(NodeType.TRANSFORM, executor.getNodeType());
    }

    @Test
    void shouldResolveStaticTemplate() {
        final var node = TransformNode.builder()
                .id("t")
                .type(NodeType.TRANSFORM)
                .bodyTemplate(HandlebarsTemplate.builder().template("{\"greeting\":\"hi\"}").build())
                .build();

        final var result = executor.execute(contextFor(node));

        assertEquals("hi", result.data().get("greeting").asText());
    }

    @Test
    void shouldReturnEmptyObjectWhenNoBodyTemplate() {
        final var node = TransformNode.builder().id("t").type(NodeType.TRANSFORM).build();

        final var result = executor.execute(contextFor(node));

        assertTrue(result.data().isObject());
        assertTrue(result.data().isEmpty());
    }

    @Test
    void shouldThrowWhenNodeIsNotTransformNode() {
        final var httpNode = HttpNode.builder().id("h").type(NodeType.HTTP).build();
        final var context = NodeExecutionContext.builder()
                .node(httpNode)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> executor.execute(context));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }
}
