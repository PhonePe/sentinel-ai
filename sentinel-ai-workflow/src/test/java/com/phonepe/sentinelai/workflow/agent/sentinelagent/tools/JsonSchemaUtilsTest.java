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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.JsonSchemaUtils;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameter;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameterType;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonSchemaUtilsTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    @Test
    void shouldBuildSchemaForEmptyParameters() {
        final var schema = JsonSchemaUtils.buildParameterSchemaFromMap(Map.of(), MAPPER);

        assertEquals("object", schema.get("type").asText());
        assertFalse(schema.get("additionalProperties").asBoolean());
        assertTrue(schema.get("properties").isObject());
        assertTrue(schema.get("properties").isEmpty());
        assertFalse(schema.has("required"));
    }

    @Test
    void shouldBuildSchemaForNullParameters() {
        final var schema = JsonSchemaUtils.buildParameterSchemaFromMap(null, MAPPER);

        assertEquals("object", schema.get("type").asText());
        assertTrue(schema.get("properties").isEmpty());
    }

    @Test
    void shouldDefaultToStringTypeWhenTypeNull() {
        final Map<String, ToolParameter> params = new LinkedHashMap<>();
        params.put("p", ToolParameter.builder().required(false).build());

        final var schema = JsonSchemaUtils.buildParameterSchemaFromMap(params, MAPPER);

        assertEquals("string", schema.get("properties").get("p").get("type").asText());
        assertFalse(schema.has("required"));
    }

    @Test
    void shouldIncludeTypeAndDescription() {
        final Map<String, ToolParameter> params = new LinkedHashMap<>();
        params.put("city",
                   ToolParameter.builder()
                           .type(ToolParameterType.STRING)
                           .description("City name")
                           .required(true)
                           .build());

        final var schema = JsonSchemaUtils.buildParameterSchemaFromMap(params, MAPPER);

        final var city = schema.get("properties").get("city");
        assertEquals("string", city.get("type").asText());
        assertEquals("City name", city.get("description").asText());
        assertEquals("city", schema.get("required").get(0).asText());
    }

    @Test
    void shouldNotAddDescriptionWhenBlank() {
        final Map<String, ToolParameter> params = new LinkedHashMap<>();
        params.put("p", ToolParameter.builder().type(ToolParameterType.INTEGER).description("  ").build());

        final var schema = JsonSchemaUtils.buildParameterSchemaFromMap(params, MAPPER);

        assertFalse(schema.get("properties").get("p").has("description"));
        assertEquals("integer", schema.get("properties").get("p").get("type").asText());
    }
}
