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

package com.phonepe.sentinelai.workflow.engine.node.models;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NodeExecutionContextTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    @Test
    void shouldNotThrowWhenSettingWorkflowDataWithNullExecutionContext() {
        final var context = NodeExecutionContext.builder().build();

        // Should be a no-op, not an NPE.
        context.setWorkflowData("k", MAPPER.getNodeFactory().numberNode(1));
        assertNull(context.getWorkflowData("k"));
    }

    @Test
    void shouldReturnNodeOutputById() {
        final Map<String, NodeExecutionData<?>> outputs = new HashMap<>();
        final var data = NodeExecutionData.builder().data("value").build();
        outputs.put("n1", data);
        final var executionContext = WorkflowExecutionContext.builder().nodeOutputs(outputs).build();
        final var context = NodeExecutionContext.builder().executionContext(executionContext).build();

        assertEquals(data, context.getNodeOutput("n1"));
    }

    @Test
    void shouldReturnNullNodeOutputWhenExecutionContextNull() {
        final var context = NodeExecutionContext.builder().build();

        assertNull(context.getNodeOutput("missing"));
    }

    @Test
    void shouldReturnNullWorkflowDataWhenExecutionContextNull() {
        final var context = NodeExecutionContext.builder().build();

        assertNull(context.getWorkflowData("k"));
    }

    @Test
    void shouldReturnWorkflowDataByKey() {
        final Map<String, com.fasterxml.jackson.databind.JsonNode> workflowData = new HashMap<>();
        workflowData.put("k", MAPPER.getNodeFactory().textNode("v"));
        final var executionContext = WorkflowExecutionContext.builder().workflowData(workflowData).build();
        final var context = NodeExecutionContext.builder().executionContext(executionContext).build();

        assertEquals("v", context.getWorkflowData("k").asText());
    }

    @Test
    void shouldSetWorkflowData() {
        final var executionContext = WorkflowExecutionContext.builder().build();
        final var context = NodeExecutionContext.builder().executionContext(executionContext).build();

        context.setWorkflowData("k", MAPPER.getNodeFactory().numberNode(7));

        assertEquals(7, context.getWorkflowData("k").asInt());
    }
}
