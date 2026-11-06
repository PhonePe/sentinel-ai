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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.AgentNodeExecutionMetadata;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.model.AzureOpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.ModelRetryPolicy;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.model.ModelSource;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.OutputGenerationMode;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.time.Duration;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs workflow model configuration through ConfiguredAgent and the native v2 wire protocols.
 */
@WireMockTest
class WorkflowModelIntegrationTest {

    private static String chatResponse() throws Exception {
        final var response = JsonUtils.createMapper().readTree("""
                {"id":"chat-1","choices":[{"index":0,"message":{"role":"assistant"},
                "finish_reason":"stop"}],"usage":{"prompt_tokens":10,"completion_tokens":5,"total_tokens":15}}
                """);
        ((ObjectNode) response.at("/choices/0/message"))
                .put("content", "{\"output\":{\"decision\":\"approved\"}}");
        return response.toString();
    }

    private static void executeAndAssertOutput(final ModelSource source, final ModelProtocol protocol)
            throws Exception {
        final var mapper = JsonUtils.createMapper();
        final var node = AgentNode.builder().id("review").type(NodeType.AGENT)
                .config(AgentPluginConfig.builder().id("reviewer").description("Review request").prompt(
                                                                                                        "Approve request")
                        .outputSchema(mapper.readTree("""
                                {"type":"object","properties":{"decision":{"type":"string"}},"required":["decision"]}
                                """))
                        .modelConfiguration(ModelConfig.builder().source(source).protocol(protocol)
                                .outputGenerationMode(OutputGenerationMode.STRUCTURED_OUTPUT)
                                .settings(ModelSettings.builder().disableTools(true).maxTokens(100).build())
                                .retryPolicy(ModelRetryPolicy.builder().maxAttempts(2)
                                        .initialDelay(Duration.ZERO).maxDelay(Duration.ZERO).build()).build())
                        .build()).build();
        final var graph = WorkflowGraph.builder().templateId("native-model").name("Native model")
                .description("Native model integration").active(true).entryNodeId("review")
                .nodes(List.of(node)).edges(List.of()).createdAt(0L).updatedAt(0L).build();

        final var result = WorkflowEngine.builder().objectMapper(mapper).build().execute(
                                                                                         graph,
                                                                                         NodeExecutionData.builder()
                                                                                                 .data(mapper
                                                                                                         .createObjectNode())
                                                                                                 .build());

        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        final var output = result.getContext().getNodeOutputs().get("review");
        final var metadata = (AgentNodeExecutionMetadata) output.metadata();
        assertTrue(metadata.error().isSuccess(), metadata.error().message());
        assertEquals("approved", ((JsonNode) output.data()).get("decision").asText());
        assertFalse(metadata.newMessages().isEmpty());
        assertEquals(15, metadata.usage().getTotalTokens());
    }

    @Test
    void shouldRunAzureDeploymentAndRetryTransientHttpFailure(final WireMockRuntimeInfo server) throws Exception {
        final var endpoint = "/openai/deployments/review-deployment/chat/completions?api-version=2024-12-01-preview";
        stubFor(post(urlEqualTo(endpoint)).inScenario("azure-retry").whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503)).willSetStateTo("ready"));
        stubFor(post(urlEqualTo(endpoint)).inScenario("azure-retry").whenScenarioStateIs("ready")
                .willReturn(okJson(chatResponse())));

        executeAndAssertOutput(AzureOpenAIModelSource.builder().name("review-deployment")
                .baseUrl(server.getHttpBaseUrl()).apiKey("azure-key").apiVersion("2024-12-01-preview").build(),
                               ModelProtocol.CHAT_COMPLETIONS);

        verify(2, postRequestedFor(urlEqualTo(endpoint)).withHeader("api-key", equalTo("azure-key")));
    }

    @Test
    void shouldRunOpenAIChatCompletionsWithBearerAuth(final WireMockRuntimeInfo server) throws Exception {
        stubFor(post(urlEqualTo("/v1/chat/completions")).willReturn(okJson(chatResponse())));

        executeAndAssertOutput(OpenAIModelSource.builder().name("test-model").baseUrl(server.getHttpBaseUrl())
                .apiKey("test-key").build(), ModelProtocol.CHAT_COMPLETIONS);

        verify(1,
               postRequestedFor(urlEqualTo("/v1/chat/completions"))
                       .withHeader("Authorization", equalTo("Bearer test-key"))
                       .withRequestBody(matchingJsonPath("$.response_format.json_schema"))
                       .withRequestBody(matchingJsonPath("$.model", equalTo("test-model"))));
    }

    @Test
    void shouldRunOpenAIResponsesProtocol(final WireMockRuntimeInfo server) throws Exception {
        final var response = JsonUtils.createMapper().readTree("""
                {"id":"resp-1","status":"completed","output":[{"type":"message","role":"assistant",
                "content":[{"type":"output_text"}]}],"usage":{"input_tokens":10,"output_tokens":5,"total_tokens":15}}
                """);
        ((ObjectNode) response.at("/output/0/content/0"))
                .put("text", "{\"output\":{\"decision\":\"approved\"}}");
        stubFor(post(urlEqualTo("/v1/responses")).willReturn(okJson(response.toString())));

        executeAndAssertOutput(OpenAIModelSource.builder().name("test-model").baseUrl(server.getHttpBaseUrl())
                .apiKey("test-key").build(), ModelProtocol.RESPONSES);

        verify(1,
               postRequestedFor(urlEqualTo("/v1/responses"))
                       .withHeader("Authorization", equalTo("Bearer test-key"))
                       .withRequestBody(matchingJsonPath("$.input")));
    }
}
