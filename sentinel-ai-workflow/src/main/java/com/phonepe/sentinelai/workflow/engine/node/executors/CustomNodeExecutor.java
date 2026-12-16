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
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.CustomNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;

import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Executor for {@link NodeType#CUSTOM} nodes.
 * <p>
 * Acts as a dispatch layer: it holds all client-provided {@link CustomNodeHandler} implementations keyed
 * by {@link CustomNodeHandler#getCustomType()} and routes each incoming {@link CustomNode} to the
 * matching handler at runtime. Instantiated by {@code WorkflowEngine.Builder} with handlers supplied via
 * {@code addCustomNodeHandler}.
 */
@Slf4j
public class CustomNodeExecutor implements NodeExecutor {

    private static final NodeType NODE_TYPE = NodeType.CUSTOM;

    private final Map<String, CustomNodeHandler> handlers;

    public CustomNodeExecutor(final Collection<CustomNodeHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(
                                          CustomNodeHandler::getCustomType,
                                          Function.identity(),
                                          (existing, duplicate) -> {
                                              log.warn("Duplicate CustomNodeHandler for customType '{}'; keeping last registration",
                                                       existing.getCustomType());
                                              return duplicate;
                                          }));
        log.info("Registered {} custom node handlers: {}", this.handlers.size(), this.handlers.keySet());
    }

    @Override
    public NodeExecutionData<?> execute(final NodeExecutionContext context) {
        if (!(context.getNode() instanceof CustomNode customNode)) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "Expected CustomNode but got: " + context.getNode().getClass());
        }

        final var config = customNode.getConfig();
        if (config == null) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "No config present on custom node: " + customNode.getId());
        }

        final var handler = handlers.get(config.getConfigType());
        if (handler == null) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "No CustomNodeHandler registered for customType: " + config
                                                  .getConfigType());
        }

        log.info("Executing custom node: {} (customType: {})", customNode.getId(), config.getConfigType());
        return handler.execute(context);
    }

    @Override
    public NodeType getNodeType() {
        return NODE_TYPE;
    }
}
