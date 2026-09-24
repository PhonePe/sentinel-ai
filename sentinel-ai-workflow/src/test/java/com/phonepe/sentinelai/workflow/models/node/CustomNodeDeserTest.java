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

package com.phonepe.sentinelai.workflow.models.node;

import com.fasterxml.jackson.annotation.JsonTypeName;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomNodeDeserTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @JsonTypeName("slack-notify")
    @Data
    @NoArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    static class SlackNodeConfig extends CustomNodeConfig {
        private String channel;
    }

    @Test
    void shouldDeserializeCustomNodeConfigSubtype() throws Exception {
        MAPPER.registerSubtypes(SlackNodeConfig.class);
        final var json = """
                {"type":"CUSTOM","id":"notify","config":{"configType":"slack-notify","channel":"#alerts"}}
                """;

        final var node = MAPPER.readValue(json, WorkflowNode.class);

        assertEquals(CustomNode.class, node.getClass());
        assertEquals(NodeType.CUSTOM, node.getType());
        final var config = ((CustomNode) node).getConfig();
        assertEquals(SlackNodeConfig.class, config.getClass());
        assertEquals("slack-notify", config.getConfigType());
        assertEquals("#alerts", ((SlackNodeConfig) config).getChannel());
    }

    @Test
    void shouldRoundTripCustomNode() throws Exception {
        MAPPER.registerSubtypes(SlackNodeConfig.class);
        final var config = new SlackNodeConfig();
        config.setConfigType("slack-notify");
        config.setChannel("#alerts");
        final var node = CustomNode.builder().id("notify").type(NodeType.CUSTOM).config(config).build();

        assertEquals(node, MAPPER.readValue(MAPPER.writeValueAsString(node), WorkflowNode.class));
    }
}
