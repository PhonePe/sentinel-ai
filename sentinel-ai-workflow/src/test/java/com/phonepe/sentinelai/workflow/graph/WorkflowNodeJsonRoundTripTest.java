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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.model.AzureOpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.node.AgentNode;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WorkflowNodeJsonRoundTripTest {

    private ObjectMapper mapper;

    @BeforeAll
    void setUp() {

        mapper = JsonUtils.createMapper();
    }

    /**
     * Regression test: old flat modelConfiguration format (no nested source/settings) must not throw —
     * unknown top-level fields are ignored gracefully.
     */
    @Test
    void shouldDeserializeAgentNodeWithFlatLegacyModelConfig() throws Exception {

        final var oldJson = "{\"type\":\"AGENT\",\"id\":\"agent-flat\",\"displayName\":\"Flat Agent\","
                + "\"config\":{\"name\":\"Flat Agent\",\"description\":\"desc\",\"prompt\":\"p\","
                + "\"modelConfiguration\":{\"provider\":\"AZURE_OPENAI\","
                + "\"modelName\":\"gpt-4\",\"temperature\":0.7}}}";

        final var deserialized = mapper.readValue(oldJson, WorkflowNode.class);
        assertInstanceOf(AgentNode.class, deserialized);
        assertEquals("agent-flat", deserialized.getId());
        assertNull(((AgentNode) deserialized).getConfig().modelConfiguration().source());
    }

    @Test
    void shouldDeserializeFlatDescriptionViaJsonUnwrapped() throws Exception {

        final var json = "{\"type\":\"HTTP\",\"id\":\"node-3\",\"displayName\":\"HTTP 1\","
                + "\"description\":\"What this node does\"}";

        final var deserialized = mapper.readValue(json, WorkflowNode.class);
        assertNotNull(deserialized.getDescription());
        assertEquals("What this node does", deserialized.getDescription());
    }

    @Test
    void shouldIgnoreLegacyNameField() throws Exception {

        final var oldJson = "{\"type\":\"HTTP\",\"id\":\"node-2\",\"name\":\"Old Name\"}";

        final var deserialized = mapper.readValue(oldJson, WorkflowNode.class);
        assertEquals("node-2", deserialized.getId());
        assertNull(deserialized.getDisplayName());
    }

    @Test
    void shouldRoundTripAgentNodeWithModelConfig() throws Exception {

        final var source = AzureOpenAIModelSource.builder()
                .name("gpt-4o")
                .apiKey("sk-test")
                .baseUrl("https://my.openai.azure.com")
                .build();
        final var settings = ModelSettings.builder()
                .temperature(0.7f)
                .maxTokens(4096)
                .build();
        final var config = AgentPluginConfig.builder()
                .id("cfg-001")
                .version("revision-2")
                .description("Does something useful")
                .prompt("You are helpful.")
                .modelConfiguration(ModelConfig.builder()
                        .source(source)
                        .protocol(ModelProtocol.CHAT_COMPLETIONS)
                        .settings(settings)
                        .build())
                .build();
        final var agentNode = AgentNode.builder()
                .id("agent-1")
                .type(NodeType.AGENT)
                .displayName("AI Agent 1")
                .config(config)
                .build();

        final var bytes = mapper.writeValueAsBytes(agentNode);

        final var deserialized = mapper.readValue(bytes, WorkflowNode.class);
        assertInstanceOf(AgentNode.class, deserialized);
        assertEquals("agent-1", deserialized.getId());
        assertEquals("AI Agent 1", deserialized.getDisplayName());

        final var deserConfig = ((AgentNode) deserialized).getConfig();
        assertEquals("revision-2", deserConfig.version());
        assertEquals("cfg-001", deserConfig.id());
        assertEquals(config.prompt(), deserConfig.prompt());
        assertNotNull(deserConfig.modelConfiguration());
        assertEquals(ModelProtocol.CHAT_COMPLETIONS, deserConfig.modelConfiguration().protocol());
        assertEquals(settings, deserConfig.modelConfiguration().settings());
        assertInstanceOf(AzureOpenAIModelSource.class, deserConfig.modelConfiguration().source());
    }

    @Test
    void shouldRoundTripDisplayName() throws Exception {

        final var node = HttpNode.builder()
                .id("node-1")
                .type(NodeType.HTTP)
                .displayName("HTTP Request 1")
                .build();

        final var json = mapper.writeValueAsString(node);

        final var deserialized = mapper.readValue(json, WorkflowNode.class);
        assertEquals("node-1", deserialized.getId());
        assertEquals("HTTP Request 1", deserialized.getDisplayName());
    }

    @Test
    void shouldRoundTripFullWorkflowGraph() throws Exception {

        final var node = HttpNode.builder()
                .id("node-1")
                .type(NodeType.HTTP)
                .displayName("My HTTP Node")
                .build();

        final var graph = WorkflowGraph.builder()
                .templateId("tpl-1")
                .name("Test Workflow")
                .description("A test")
                .version(1)
                .active(true)
                .nodes(List.of(node))
                .edges(List.of())
                .entryNodeId("node-1")
                .createdAt(System.currentTimeMillis())
                .updatedAt(System.currentTimeMillis())
                .build();

        final var bytes = mapper.writeValueAsBytes(graph);

        final var deserialized = mapper.readValue(bytes, WorkflowGraph.class);
        assertEquals("tpl-1", deserialized.templateId());
        assertEquals(1, deserialized.nodes().size());
        assertEquals("node-1", deserialized.nodes().get(0).getId());
        assertEquals("My HTTP Node", deserialized.nodes().get(0).getDisplayName());
    }
}
