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

package com.phonepe.sentinelai.workflow.engine.utils;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowExecutionContextUtilsTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    @Test
    void shouldBuildEmptyContextWhenExecutionContextNull() {
        final var result = WorkflowExecutionContextUtils.buildEvaluationContext(
                                                                                (WorkflowExecutionContext) null,
                                                                                MAPPER);

        assertTrue(result.get("node").isObject());
        assertTrue(result.get("node").isEmpty());
        assertTrue(result.get("execution").get("customData").isObject());
    }

    @Test
    void shouldExposeNodeOutputsUnderJsonWrapper() {
        final Map<String, NodeExecutionData<?>> outputs = new HashMap<>();
        outputs.put("fetch",
                    NodeExecutionData.builder()
                            .data(MAPPER.createObjectNode().put("temperature", 25))
                            .build());
        final var ctx = WorkflowExecutionContext.builder().nodeOutputs(outputs).build();

        final var result = WorkflowExecutionContextUtils.buildEvaluationContext(ctx, MAPPER);

        assertEquals(25, result.get("node").get("fetch").get("json").get("temperature").asInt());
    }

    @Test
    void shouldExposeWorkflowDataUnderCustomData() {
        final Map<String, com.fasterxml.jackson.databind.JsonNode> workflowData = new HashMap<>();
        workflowData.put("flag", MAPPER.getNodeFactory().booleanNode(true));
        final var ctx = WorkflowExecutionContext.builder().workflowData(workflowData).build();

        final var result = WorkflowExecutionContextUtils.buildEvaluationContext(ctx, MAPPER);

        assertTrue(result.get("execution").get("customData").get("flag").asBoolean());
    }

    @Test
    void shouldHandleNullNodeExecutionContextOverload() {
        final var result = WorkflowExecutionContextUtils.buildEvaluationContext(
                                                                                (com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext) null,
                                                                                MAPPER);

        assertTrue(result.get("node").isEmpty());
    }
}
