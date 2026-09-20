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

import lombok.Builder;

/**
 * Represents a single output object produced by a node.
 * Parameterised so that built-in nodes carry {@code JsonNode} while custom nodes
 * can carry any typed object directly.
 *
 * @param data     output data produced by this node. Built-in nodes use {@code JsonNode};
 *                 custom nodes may use any domain object.
 * @param metadata node-type-specific execution metadata, when available
 * @param <T>      the type of the output data
 */
@Builder
public record NodeExecutionData<T>(
        T data,
        NodeExecutionMetadata metadata
) {

}
