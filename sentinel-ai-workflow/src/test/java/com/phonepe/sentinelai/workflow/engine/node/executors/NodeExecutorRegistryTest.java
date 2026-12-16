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

package com.phonepe.sentinelai.workflow.engine.node.executors;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.NodeType;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NodeExecutorRegistryTest {

    private static NodeExecutor executorOf(final NodeType type) {
        return new NodeExecutor() {
            @Override
            public NodeExecutionData<?> execute(final NodeExecutionContext context) {
                return NodeExecutionData.builder().data(type.name()).build();
            }

            @Override
            public NodeType getNodeType() {
                return type;
            }
        };
    }

    @Test
    void shouldExposeRegisteredTypes() {
        final var registry = new NodeExecutorRegistry(Set.of(
                                                             executorOf(NodeType.TRANSFORM),
                                                             executorOf(NodeType.CUSTOM)));

        final var types = registry.getRegisteredTypes();
        assertTrue(types.contains(NodeType.TRANSFORM));
        assertTrue(types.contains(NodeType.CUSTOM));
    }

    @Test
    void shouldReturnEmptyForUnregisteredType() {
        final var registry = new NodeExecutorRegistry(Set.of(executorOf(NodeType.TRANSFORM)));

        assertFalse(registry.getExecutor(NodeType.AGENT).isPresent());
    }

    @Test
    void shouldReturnRegisteredExecutor() {
        final var transform = executorOf(NodeType.TRANSFORM);
        final var registry = new NodeExecutorRegistry(Set.of(transform, executorOf(NodeType.HTTP)));

        assertSame(transform, registry.getExecutor(NodeType.TRANSFORM).orElseThrow());
    }
}
