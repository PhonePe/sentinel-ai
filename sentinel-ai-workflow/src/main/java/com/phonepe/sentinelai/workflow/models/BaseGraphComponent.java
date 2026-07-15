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

package com.phonepe.sentinelai.workflow.models;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Map;

/**
 * Abstract base for every first-class graph component: nodes, edges, and tool definitions.
 * <p>
 * <h3>Extensible context map</h3>
 * All consumer-specific data (UI metadata, annotations, execution hints, etc.) is stored in
 * the {@link #context} map. The execution engine treats this field as opaque, pass-through
 * data — it is preserved across serialise/deserialise cycles but is never read during
 * graph traversal.
 * <p>
 * Consumers store their own data objects under well-known keys.
 * For example, a visual workflow editor might store canvas positions under key {@code "uiMetadata"}.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public abstract class BaseGraphComponent {

    // ── Fields ────────────────────────────────────────────────────────────────

    /**
     * Extensible context map for consumer-specific data.
     * <p>
     * Each entry maps a well-known key to an arbitrary data object.
     * The execution engine never reads or modifies this map — it is purely pass-through
     * data preserved across serialisation/deserialisation.
     * <p>
     * Values are deserialised as raw JSON structures (maps/lists/primitives) by default.
     * Consumers may convert values to typed objects at the application layer.
     * <p>
     * Omitted from JSON output when {@code null} or empty.
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Map<String, Object> context;

}
