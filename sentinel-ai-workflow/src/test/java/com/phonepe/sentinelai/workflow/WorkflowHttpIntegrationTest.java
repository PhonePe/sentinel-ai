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

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.HttpMethod;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;

@WireMockTest
class WorkflowHttpIntegrationTest {

    @Test
    void shouldRenderHttpRequestAndExposeParsedResponseToDownstreamNode(final WireMockRuntimeInfo server) {
        final var mapper = JsonUtils.createMapper();
        stubFor(post(urlEqualTo("/orders/order-1")).willReturn(okJson("{\"status\":\"accepted\"}")));
        final var http = HttpNode.builder().id("send").type(NodeType.HTTP)
                .config(HttpPluginConfig.builder().requestSpec(HttpRequestSpec.builder()
                        .method(HttpMethod.POST)
                        .url(server.getHttpBaseUrl() + "/orders/{{jmespath \"node.__input__.json.orderId\"}}")
                        .headers(Map.of("X-Tenant", "tenant-1")).body("{\"ignored\":true}").build()).build())
                .bodyTemplate(HandlebarsTemplate.builder()
                        .template("{\"quantity\": {{json \"node.__input__.json.quantity\"}} }").build()).build();
        final var transform = TransformNode.builder().id("result").type(NodeType.TRANSFORM)
                .bodyTemplate(HandlebarsTemplate.builder()
                        .template("{\"status\": {{json \"node.send.json.status\"}} }").build()).build();
        final var graph = WorkflowGraph.builder().templateId("http").name("HTTP").description("HTTP pipeline")
                .active(true).entryNodeId("send").nodes(List.of(http, transform))
                .edges(List.of(WorkflowEdge.builder().fromNodeId("send").toNodeId("result").build()))
                .createdAt(0L).updatedAt(0L).build();

        final var result = WorkflowEngine.builder().objectMapper(mapper).build().execute(graph,
                                                                                         NodeExecutionData.builder()
                                                                                                 .data(mapper
                                                                                                         .createObjectNode()
                                                                                                         .put("orderId",
                                                                                                              "order-1")
                                                                                                         .put("quantity",
                                                                                                              2))
                                                                                                 .build());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertEquals("accepted",
                     mapper.valueToTree(result.getContext().getNodeOutputs().get("result").data())
                             .get("status").asText());
        verify(1,
               postRequestedFor(urlEqualTo("/orders/order-1"))
                       .withHeader("X-Tenant", equalTo("tenant-1")).withRequestBody(equalToJson("{\"quantity\":2}")));
    }
}
