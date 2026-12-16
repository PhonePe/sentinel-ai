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

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.CustomNode;

/**
 * Implemented by clients to provide custom node execution logic.
 * <p>
 * At startup, one or more {@code CustomNodeHandler} implementations are registered with the engine (via
 * {@code WorkflowEngine.Builder#addCustomNodeHandler}). The engine routes each {@link CustomNode} whose
 * {@code customType} matches {@link #getCustomType()} to this handler.
 * <p>
 * Example implementation:
 * <pre>{@code
 * public class SlackNotifyHandler implements CustomNodeHandler {
 *
 * @Override
 * public String getCustomType() {
 * return "slack-notify";
 * }
 *
 * @Override
 *           public NodeExecutionData<?> execute(NodeExecutionContext context) {
 *           SlackNodeConfig config = (SlackNodeConfig) ((CustomNode) context.getNode()).getConfig();
 *           // read config, produce output ...
 *           return NodeExecutionData.builder().data(myTypedObject).build();
 *           }
 *           }
 *           }</pre>
 */
public interface CustomNodeHandler {

    /**
     * Execute the custom node logic.
     *
     * @param context execution context; cast {@code ((CustomNode) context.getNode()).getConfig()} to the
     *                concrete {@link com.phonepe.sentinelai.workflow.models.node.CustomNodeConfig} subtype.
     * @return the output data produced by this node
     */
    NodeExecutionData<?> execute(NodeExecutionContext context);

    /**
     * Unique string identifier for this handler. Must match the {@code configType} field on the
     * {@link com.phonepe.sentinelai.workflow.models.node.CustomNodeConfig} that this handler is
     * intended to process.
     *
     * @return non-null, non-blank custom type string
     */
    String getCustomType();
}
