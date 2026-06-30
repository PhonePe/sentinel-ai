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

package com.phonepe.sentinelai.workflow.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

/**
 * Serialization/deserialization helper backed by a single, workflow-configured {@link ObjectMapper}.
 * The mapper is preconfigured via {@link MapperUtils} so library consumers can use the engine without
 * wiring their own Jackson setup; it can also be replaced via {@link #setMapper(ObjectMapper)}.
 */
@Slf4j
@UtilityClass
public class SerDe {

    @Getter
    @Setter
    private ObjectMapper mapper = createDefaultMapper();

    public <T> T convertValue(final String data, final Class<T> clazz) {
        try {
            return mapper.readValue(data, clazz);
        }
        catch (final JsonProcessingException e) {
            log.error("Error deserializing data to class: {} data:{} ", clazz.getName(), data, e);
            throw WorkflowException.propagate(WorkflowErrorType.DESERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    public <T> T readValue(final byte[] value, final Class<T> valueType) {
        try {
            if (value == null) {
                return null;
            }
            return mapper.readValue(value, valueType);
        }
        catch (final Exception e) {
            log.error("Deserialization failed for type {}: {}", valueType.getSimpleName(), e.getMessage(), e);
            throw WorkflowException.propagate(WorkflowErrorType.DESERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    public <T> T readValue(final byte[] value, final TypeReference<T> typeReference) {
        try {
            if (value == null) {
                return null;
            }
            return mapper.readValue(value, typeReference);
        }
        catch (final Exception e) {
            log.error("Deserialization failed for type {}: {}",
                      typeReference.getType().getTypeName(),
                      e.getMessage(),
                      e);
            throw WorkflowException.propagate(WorkflowErrorType.DESERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    public byte[] toBytes(final Object data) {
        try {
            return mapper.writeValueAsBytes(data);
        }
        catch (final JsonProcessingException e) {
            throw WorkflowException.propagate(WorkflowErrorType.SERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    public JsonNode toJsonNode(final Object data) {
        return mapper.valueToTree(data);
    }

    public JsonNode toJsonNode(final String data) {
        try {
            return mapper.readTree(data);
        }
        catch (final JsonProcessingException e) {
            throw WorkflowException.propagate(WorkflowErrorType.DESERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    /**
     * Lenient JSON parser: returns the parsed {@link JsonNode} when the input is valid JSON, a
     * {@code TextNode} when it is not, or {@code NullNode} when blank/null.
     */
    public JsonNode toJsonNodeLenient(final String data) {
        if (StringUtils.isBlank(data)) {
            return mapper.nullNode();
        }
        try {
            return mapper.readTree(data);
        }
        catch (final Exception e) {
            return mapper.getNodeFactory().textNode(data);
        }
    }

    public String toString(final Object data) {
        try {
            return mapper.writeValueAsString(data);
        }
        catch (final JsonProcessingException e) {
            throw WorkflowException.propagate(WorkflowErrorType.SERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    public <T> T treeToValue(final JsonNode data, final Class<T> clazz) {
        try {
            return mapper.treeToValue(data, clazz);
        }
        catch (final JsonProcessingException e) {
            throw WorkflowException.propagate(WorkflowErrorType.DESERIALIZATION_ERROR, e, e.getMessage());
        }
    }

    /**
     * If the given node is a text node whose content is valid JSON (object or array), parse it into a
     * structured {@link JsonNode}. Returns the original node unchanged if it is not textual or does not
     * contain parseable JSON.
     */
    public JsonNode tryParseJsonText(final JsonNode node) {
        if (!node.isTextual()) {
            return node;
        }
        final var text = node.asText().trim();
        if (!text.startsWith("{") && !text.startsWith("[")) {
            return node;
        }
        try {
            return mapper.readTree(text);
        }
        catch (final Exception e) {
            log.debug("Text looks like JSON but failed to parse, keeping as-is: {}", e.getMessage());
            return node;
        }
    }

    private ObjectMapper createDefaultMapper() {
        final var defaultMapper = new ObjectMapper();
        MapperUtils.configureMapper(defaultMapper);
        return defaultMapper;
    }
}
