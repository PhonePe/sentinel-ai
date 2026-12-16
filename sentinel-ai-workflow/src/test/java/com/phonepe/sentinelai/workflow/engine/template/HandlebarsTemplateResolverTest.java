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

package com.phonepe.sentinelai.workflow.engine.template;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.TemplateResolverType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandlebarsTemplateResolverTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final HandlebarsTemplateResolver resolver = new HandlebarsTemplateResolver(new HandleBarsService(MAPPER),
                                                                                       MAPPER);

    @Test
    void shouldRenderStaticJsonTemplate() {
        final var template = HandlebarsTemplate.builder().template("{\"a\":1}").build();

        final var result = resolver.resolve(template, MAPPER.createObjectNode());

        assertEquals(1, result.get("a").asInt());
    }

    @Test
    void shouldRenderTemplateWithJmespathHelper() {
        final var template = HandlebarsTemplate.builder()
                .template("{\"name\":\"{{jmespath \"node.a.json.name\"}}\"}")
                .build();
        final var context = MAPPER.createObjectNode();
        final var nodeNode = MAPPER.createObjectNode();
        final var aNode = MAPPER.createObjectNode();
        aNode.set("json", MAPPER.createObjectNode().put("name", "bob"));
        nodeNode.set("a", aNode);
        context.set("node", nodeNode);

        final var result = resolver.resolve(template, context);

        assertEquals("bob", result.get("name").asText());
    }

    @Test
    void shouldReportType() {
        assertEquals(TemplateResolverType.HANDLE_BAR, resolver.type());
    }

    @Test
    void shouldReturnEmptyObjectWhenRenderedBlank() {
        final var template = HandlebarsTemplate.builder().template("{{jmespath \"node.missing\"}}").build();

        final var result = resolver.resolve(template, MAPPER.createObjectNode());

        assertTrue(result.isObject());
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldWrapNonJsonRenderAsTextNode() {
        final var template = HandlebarsTemplate.builder().template("just plain text").build();

        final var result = resolver.resolve(template, MAPPER.createObjectNode());

        assertTrue(result.isTextual());
        assertEquals("just plain text", result.asText());
    }
}
