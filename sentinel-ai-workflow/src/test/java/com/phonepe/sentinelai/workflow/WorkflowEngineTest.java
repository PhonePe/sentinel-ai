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

package com.phonepe.sentinelai.workflow;

import com.fasterxml.jackson.annotation.JsonTypeName;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeHandler;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.edge.ConditionExpression;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.CustomNode;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;
import com.phonepe.sentinelai.workflow.models.options.AgentNodeExecutionOptions;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowEngineTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    static class EchoHandler implements CustomNodeHandler {
        @Override
        public NodeExecutionData<?> execute(final NodeExecutionContext context) {
            return NodeExecutionData.builder().data("echoed").build();
        }

        @Override
        public String getCustomType() {
            return "echo";
        }
    }

    @JsonTypeName("echo")
    static class EchoNode extends CustomNode {
        @lombok.Builder
        EchoNode(final String id, final NodeType type, final String customType) {
            setId(id);
            setType(type);
            setCustomType(customType);
        }
    }

    private static WorkflowNode transform(final String id, final String template) {
        return TransformNode.builder()
                .id(id)
                .type(NodeType.TRANSFORM)
                .bodyTemplate(HandlebarsTemplate.builder().template(template).build())
                .build();
    }

    @Test
    void shouldDispatchCustomNodeHandler() {
        MAPPER.registerSubtypes(EchoNode.class);
        final var engine = WorkflowEngine.builder()
                .objectMapper(MAPPER)
                .addCustomNodeHandler(new EchoHandler())
                .build();

        final var graph = WorkflowGraph.builder()
                .templateId("wf").name("wf").description("d").active(true)
                .entryNodeId("e")
                .nodes(List.of(EchoNode.builder().id("e").type(NodeType.CUSTOM).customType("echo").build()))
                .edges(List.of())
                .createdAt(0L).updatedAt(0L)
                .build();

        final var result = engine.execute(graph,
                                          NodeExecutionData.builder().data(MAPPER.createObjectNode())
                                                  .build());
        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertEquals("echoed", ((NodeExecutionData<?>) result.getContext().getNodeOutputs().get("e")).data());
    }

    @Test
    void shouldFollowConditionalBranch() throws Exception {
        final var engine = WorkflowEngine.builder().objectMapper(MAPPER).build();
        final var graph = WorkflowGraph.builder()
                .templateId("wf").name("wf").description("d").active(true)
                .entryNodeId("start")
                .nodes(List.of(
                               transform("start", "{\"status\":\"ok\"}"),
                               transform("yes", "{\"branch\":\"yes\"}"),
                               transform("no", "{\"branch\":\"no\"}")))
                .edges(List.of(
                               WorkflowEdge.builder().fromNodeId("start").toNodeId("yes")
                                       .condition(new ConditionExpression(ExpressionLanguage.HOPE_LANG,
                                                                          "\"$.node.start.json.status\" == \"ok\""))
                                       .build(),
                               WorkflowEdge.builder().fromNodeId("start").toNodeId("no")
                                       .condition(new ConditionExpression(ExpressionLanguage.HOPE_LANG,
                                                                          "\"$.node.start.json.status\" == \"fail\""))
                                       .build()))
                .createdAt(0L).updatedAt(0L)
                .build();

        final var result = engine.execute(graph,
                                          NodeExecutionData.builder().data(MAPPER.createObjectNode())
                                                  .build());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertTrue(result.getContext().getNodeOutputs().containsKey("yes"));
        assertTrue(!result.getContext().getNodeOutputs().containsKey("no"));
    }

    @Test
    void shouldRunLinearTransformChain() throws Exception {
        final var engine = WorkflowEngine.builder().objectMapper(MAPPER).build();
        final var graph = WorkflowGraph.builder()
                .templateId("wf").name("wf").description("d").active(true)
                .entryNodeId("a")
                .nodes(List.of(
                               transform("a", "{\"status\":\"ok\",\"name\":{{json \"node.__input__.json.name\"}} }"),
                               transform("b", "{\"greeting\":\"hi {{jmespath \"node.a.json.name\"}}\"}")))
                .edges(List.of(WorkflowEdge.builder().fromNodeId("a").toNodeId("b").build()))
                .createdAt(0L).updatedAt(0L)
                .build();

        final var result = engine.execute(graph,
                                          NodeExecutionData.builder().data(MAPPER.readTree("{\"name\":\"alice\"}"))
                                                  .build());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        final var bOut = result.getContext().getNodeOutputs().get("b").data();
        assertEquals("hi alice", MAPPER.valueToTree(bOut).get("greeting").asText());
    }

    @Test
    void shouldRetainExecutionOptions() {
        final var engine = WorkflowEngine.builder().objectMapper(MAPPER).build();
        final var graph = WorkflowGraph.builder()
                .templateId("wf").name("wf").description("d").active(true)
                .entryNodeId("start")
                .nodes(List.of(transform("start", "{}")))
                .edges(List.of())
                .createdAt(0L).updatedAt(0L)
                .build();
        final var metadata = AgentRequestMetadata.builder().sessionId("session").build();
        final var options = AgentNodeExecutionOptions.builder().requestMetadata(metadata).build();

        final var result = engine.execute(graph,
                                          NodeExecutionData.builder().data(MAPPER.createObjectNode()).build(),
                                          Map.of("agent", options));

        assertEquals(Map.of("agent", options), result.getContext().getNodeOptions());
        assertEquals("wf", result.getContext().getTemplateId());
    }
}
