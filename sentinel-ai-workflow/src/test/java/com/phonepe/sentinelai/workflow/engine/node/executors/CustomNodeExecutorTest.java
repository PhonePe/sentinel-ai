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
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.CustomNode;
import com.phonepe.sentinelai.workflow.models.node.CustomNodeConfig;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomNodeExecutorTest {

    private static final class RecordingHandler implements CustomNodeHandler {
        private final String type;
        private final String payload;

        private RecordingHandler(final String type) {
            this(type, null);
        }

        private RecordingHandler(final String type, final String payload) {
            this.type = type;
            this.payload = payload;
        }

        @Override
        public NodeExecutionData<?> execute(final NodeExecutionContext context) {
            return NodeExecutionData.builder().data(payload != null ? payload : "handled-" + type).build();
        }

        @Override
        public String getCustomType() {
            return type;
        }
    }

    /**
     * Minimal concrete {@link CustomNodeConfig} for dispatch tests.
     */
    private static final class TestCustomNodeConfig extends CustomNodeConfig {
    }

    private static CustomNode customNode(final String id, final String customType) {
        final var config = new TestCustomNodeConfig();
        config.setConfigType(customType);
        final var node = new CustomNode();
        node.setId(id);
        node.setType(NodeType.CUSTOM);
        node.setConfig(config);
        return node;
    }

    @Test
    void shouldDispatchToMatchingHandler() {
        final var executor = new CustomNodeExecutor(List.of(new RecordingHandler("echo")));
        final var context = NodeExecutionContext.builder().node(customNode("n", "echo")).build();

        final var result = executor.execute(context);

        assertEquals("handled-echo", result.data());
    }

    @Test
    void shouldKeepLastRegistrationForDuplicateCustomType() {
        final var first = new RecordingHandler("dup", "first");
        final var second = new RecordingHandler("dup", "second-wins");
        final var executor = new CustomNodeExecutor(List.of(first, second));
        final var context = NodeExecutionContext.builder().node(customNode("n", "dup")).build();

        assertEquals("second-wins", executor.execute(context).data());
    }

    @Test
    void shouldReportNodeType() {
        final var executor = new CustomNodeExecutor(List.of());
        assertEquals(NodeType.CUSTOM, executor.getNodeType());
    }

    @Test
    void shouldThrowWhenNoHandlerRegistered() {
        final var executor = new CustomNodeExecutor(List.of(new RecordingHandler("echo")));
        final var context = NodeExecutionContext.builder().node(customNode("n", "unknown")).build();

        final var ex = assertThrows(WorkflowException.class, () -> executor.execute(context));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }

    @Test
    void shouldThrowWhenNodeIsNotCustomNode() {
        final var executor = new CustomNodeExecutor(List.of());
        final var transform = TransformNode.builder().id("t").type(NodeType.TRANSFORM).build();
        final var context = NodeExecutionContext.builder().node(transform).build();

        final var ex = assertThrows(WorkflowException.class, () -> executor.execute(context));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }
}
