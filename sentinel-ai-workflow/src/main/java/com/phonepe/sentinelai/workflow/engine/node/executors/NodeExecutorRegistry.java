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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.framework.Registry;
import com.phonepe.sentinelai.workflow.models.node.NodeType;

import java.util.Optional;
import java.util.Set;

/**
 * Registry for node executors. Executors are registered by node type.
 */
public class NodeExecutorRegistry extends Registry<NodeType, NodeExecutor> {

    public NodeExecutorRegistry(final Set<NodeExecutor> executorSet) {
        super(executorSet,
              NodeExecutor::getNodeType,
              WorkflowErrorType.INTERNAL_ERROR,
              nodeType -> "No executor registered for node type: " + nodeType);
    }

    /**
     * Get executor for a node type.
     *
     * @param nodeType The node type
     * @return Optional containing the executor if found
     */
    public Optional<NodeExecutor> getExecutor(final NodeType nodeType) {
        return find(nodeType);
    }

    /**
     * Get all registered node types.
     *
     * @return Set of node types
     */
    public Set<NodeType> getRegisteredTypes() {
        return registeredKeys();
    }
}
