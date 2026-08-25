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
import com.phonepe.sentinelai.workflow.engine.http.HttpResponse;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.node.plugins.HttpPluginExecutor;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HttpNodeExecutorTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final HttpPluginExecutor pluginExecutor = mock(HttpPluginExecutor.class);
    private final HttpNodeExecutor executor = new HttpNodeExecutor(pluginExecutor, MAPPER);

    private static NodeExecutionContext contextFor(final HttpNode node) {
        return NodeExecutionContext.builder()
                .node(node)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();
    }

    private static HttpNode httpNode() {
        return HttpNode.builder()
                .id("h")
                .type(NodeType.HTTP)
                .config(HttpPluginConfig.builder().build())
                .build();
    }

    @Test
    void shouldParseJsonResponseBody() {
        when(pluginExecutor.execute(any(HttpPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(HttpResponse.builder()
                        .body("{\"temperature\":25}")
                        .statusCode(200)
                        .successful(true)
                        .build());

        final var result = executor.execute(contextFor(httpNode()));

        assertEquals(25, result.data().get("temperature").asInt());
    }

    @Test
    void shouldReportNodeType() {
        assertEquals(NodeType.HTTP, executor.getNodeType());
    }

    @Test
    void shouldReturnErrorPayloadWhenExecutionThrows() {
        when(pluginExecutor.execute(any(HttpPluginConfig.class), any(NodeExecutionContext.class)))
                .thenThrow(new RuntimeException("connection refused"));

        final var result = executor.execute(contextFor(httpNode()));

        assertFalse(result.data().get("success").asBoolean());
        assertEquals("connection refused", result.data().get("error").asText());
    }

    @Test
    void shouldThrowWhenNodeIsNotHttpNode() {
        final var transform = TransformNode.builder().id("t").type(NodeType.TRANSFORM).build();
        final var context = NodeExecutionContext.builder()
                .node(transform)
                .executionContext(WorkflowExecutionContext.builder().build())
                .build();

        final var ex = assertThrows(WorkflowException.class, () -> executor.execute(context));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }

    @Test
    void shouldWrapNonJsonResponseBody() {
        when(pluginExecutor.execute(any(HttpPluginConfig.class), any(NodeExecutionContext.class)))
                .thenReturn(HttpResponse.builder()
                        .body("plain text")
                        .statusCode(201)
                        .successful(true)
                        .build());

        final var result = executor.execute(contextFor(httpNode()));

        assertEquals(201, result.data().get("statusCode").asInt());
        assertEquals("plain text", result.data().get("body").asText());
        assertEquals(true, result.data().get("success").asBoolean());
    }
}
