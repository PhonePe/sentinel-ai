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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.phonepe.sentinelai.workflow.models.tools.BaseToolDefinition;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameter;
import com.phonepe.sentinelai.workflow.models.tools.ToolParameterType;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Objects;

/**
 * Utility class for building JSON Schema definitions from tool parameters.
 * Used for OpenAI/Azure OpenAI tool function calling compatibility.
 * <p>
 * JSON Schema is used to define the structure of tool parameters that LLMs can call.
 * This ensures type safety and validation for tool invocations.
 */
@Slf4j
@UtilityClass
public class JsonSchemaUtils {

    private static final String TYPE_FIELD = "type";
    private static final String OBJECT_TYPE = "object";
    private static final String ADDITIONAL_PROPERTIES_FIELD = "additionalProperties";
    private static final String PROPERTIES_FIELD = "properties";
    private static final String REQUIRED_FIELD = "required";
    private static final String DESCRIPTION_FIELD = "description";

    /**
     * Build JSON Schema from any BaseToolDefinition.
     * Creates a schema compatible with OpenAI function calling API.
     *
     * @param toolDef Base tool definition containing parameters
     * @param mapper  Jackson mapper used to construct the schema nodes
     * @return JsonNode representing the JSON Schema
     */
    public JsonNode buildParameterSchema(final BaseToolDefinition toolDef, final ObjectMapper mapper) {
        return buildParameterSchemaFromMap(toolDef.getParameters(), mapper);
    }

    /**
     * Build JSON Schema from a parameter map.
     * Creates a schema compatible with OpenAI function calling API.
     *
     * @param parameters Map of parameter names to parameter definitions
     * @param mapper     Jackson mapper used to construct the schema nodes
     * @return JsonNode representing the JSON Schema
     */
    public JsonNode buildParameterSchemaFromMap(final Map<String, ? extends ToolParameter> parameters,
                                                final ObjectMapper mapper) {
        final var schema = mapper.createObjectNode();
        schema.put(TYPE_FIELD, OBJECT_TYPE);

        // Azure OpenAI requires additionalProperties to be false
        schema.put(ADDITIONAL_PROPERTIES_FIELD, false);

        final var properties = mapper.createObjectNode();
        final var required = mapper.createArrayNode();

        // Extract parameters from map
        if (!Objects.isNull(parameters) && !parameters.isEmpty()) {
            parameters.forEach((paramName, paramDef) -> addParameterToSchema(paramName, paramDef, properties, required)
            );
        }

        schema.set(PROPERTIES_FIELD, properties);
        if (!required.isEmpty()) {
            schema.set(REQUIRED_FIELD, required);
        }

        return schema;
    }

    /**
     * Add a single parameter to the schema properties and required array.
     *
     * @param paramName  Parameter name
     * @param paramDef   Parameter definition
     * @param properties ObjectNode to add property to
     * @param required   ArrayNode to add required field to
     */
    private void addParameterToSchema(
                                      final String paramName,
                                      final ToolParameter paramDef,
                                      final ObjectNode properties,
                                      final ArrayNode required) {

        final var paramSchema = properties.objectNode();

        // Get JSON Schema type from enum
        final var paramType = Objects.isNull(paramDef.type())
                ? ToolParameterType.STRING
                : paramDef.type();

        paramSchema.put(TYPE_FIELD, paramType.getJsonSchemaType());

        // Add description if present
        final var description = paramDef.description();
        if (!Objects.isNull(description) && !description.isBlank()) {
            paramSchema.put(DESCRIPTION_FIELD, description);
        }

        properties.set(paramName, paramSchema);

        // Mark as required if specified
        if (Boolean.TRUE.equals(paramDef.required())) {
            required.add(paramName);
        }
    }
}
