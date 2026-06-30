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
import com.phonepe.sentinelai.workflow.models.node.NodeType;

/**
 * Interface for node executors. Each node type (agent, http, transform, custom) has its own executor
 * implementation.
 */
public interface NodeExecutor {

    /**
     * Execute the node logic.
     *
     * @param context The execution context containing node config and execution data
     * @return The output data produced by the node
     */
    NodeExecutionData<?> execute(NodeExecutionContext context);

    /**
     * Get the node type this executor handles.
     *
     * @return The node type
     */
    NodeType getNodeType();
}
