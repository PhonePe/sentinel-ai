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

package com.phonepe.sentinelai.workflow.models.tools;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import lombok.Getter;

/**
 * Enum representing tool parameter types.
 * Maps to JSON Schema types for OpenAI compatibility.
 * Used by both HTTP tools and Agent tools.
 */
@Getter
public enum ToolParameterType {
    STRING("string"),
    INTEGER("integer"),
    DOUBLE("number"),
    BOOLEAN("boolean"),
    OBJECT("object"),
    ARRAY("array");

    @JsonValue
    private final String jsonSchemaType;

    ToolParameterType(final String jsonSchemaType) {
        this.jsonSchemaType = jsonSchemaType;
    }

    @JsonCreator
    public static ToolParameterType fromJson(final String value) {
        for (final var entry : values()) {
            if (entry.jsonSchemaType.equalsIgnoreCase(value) || entry.name().equalsIgnoreCase(value)) {
                return entry;
            }
        }
        throw new IllegalArgumentException("Unknown ToolParameterType: " + value);
    }
}
