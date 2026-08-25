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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ToolParameterTypeTest {

    @Test
    void shouldExposeJsonSchemaType() {
        assertEquals("string", ToolParameterType.STRING.getJsonSchemaType());
        assertEquals("integer", ToolParameterType.INTEGER.getJsonSchemaType());
        assertEquals("number", ToolParameterType.DOUBLE.getJsonSchemaType());
        assertEquals("boolean", ToolParameterType.BOOLEAN.getJsonSchemaType());
        assertEquals("object", ToolParameterType.OBJECT.getJsonSchemaType());
        assertEquals("array", ToolParameterType.ARRAY.getJsonSchemaType());
    }

    @Test
    void shouldParseFromEnumNameCaseInsensitively() {
        assertEquals(ToolParameterType.INTEGER, ToolParameterType.fromJson("INTEGER"));
        assertEquals(ToolParameterType.BOOLEAN, ToolParameterType.fromJson("Boolean"));
    }

    @Test
    void shouldParseFromJsonSchemaType() {
        assertEquals(ToolParameterType.DOUBLE, ToolParameterType.fromJson("number"));
        assertEquals(ToolParameterType.STRING, ToolParameterType.fromJson("string"));
    }

    @Test
    void shouldThrowForUnknownValue() {
        assertThrows(IllegalArgumentException.class, () -> ToolParameterType.fromJson("nope"));
    }
}
