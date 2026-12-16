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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor;

import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.CustomToolContext;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * Holds all registered {@link CustomToolHandler} implementations keyed by
 * {@link CustomToolHandler#getCustomType()} and routes each incoming
 * {@link CustomToolContext} to the matching handler at invocation time.
 * <p>
 * <strong>Guice path</strong> — handlers are contributed via
 * {@code Multibinder<CustomToolHandler>} in a client Guice module and passed as the injected
 * {@code Set}.
 * <p>
 * <strong>SDK path</strong> — instantiated directly by the workflow engine builder
 * with the handlers supplied via {@code addCustomToolHandler}.
 */
@Slf4j
public class CustomToolExecutor implements ToolExecutor<CustomToolContext> {

    private final Map<String, CustomToolHandler> handlers;

    public CustomToolExecutor(final Collection<CustomToolHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(
                                          CustomToolHandler::getCustomType,
                                          Function.identity(),
                                          (existing, duplicate) -> {
                                              log.warn("Duplicate CustomToolHandler for customType '{}'; keeping last registration",
                                                       existing.getCustomType());
                                              return duplicate;
                                          }));
        log.debug("Registered {} custom tool handlers: {}", this.handlers.size(), this.handlers.keySet());
    }

    @Override
    public ExternalTool.ExternalToolResponse execute(final CustomToolContext context) {

        final var toolDef = context.toolDefinition();
        final var handler = handlers.get(toolDef.getCustomType());

        if (handler == null) {
            throw WorkflowException.raise(
                                          WorkflowErrorType.INTERNAL_ERROR,
                                          "No CustomToolHandler registered for customType: " + toolDef.getCustomType());
        }

        log.debug("Executing custom tool: {} (customType: {})", toolDef.getName(), toolDef.getCustomType());
        return handler.execute(toolDef, context.inputData().toString(), context.runContext());
    }
}
