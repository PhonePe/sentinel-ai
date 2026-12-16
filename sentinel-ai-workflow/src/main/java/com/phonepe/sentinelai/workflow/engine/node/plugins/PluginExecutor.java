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

package com.phonepe.sentinelai.workflow.engine.node.plugins;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.ToolExecutionContext;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;

/**
 * Base class for plugin executors that provides a consistent two-method contract:
 * <ol>
 * <li>{@link #execute(Object, ToolExecutionContext)} — tool execution with invocation-scoped input.</li>
 * <li>{@link #execute(Object, NodeExecutionContext)} — context-aware execution where the
 * implementation resolves any required field values from the workflow execution context.</li>
 * </ol>
 *
 * @param <C> plugin config type (e.g. {@code HttpPluginConfig}, {@code AgentPluginConfig})
 * @param <R> result type (e.g. {@code HttpResponse}, {@code WorkflowAgentOutput<JsonNode>})
 * @param <T> tool execution context type
 */
public abstract class PluginExecutor<C, R, T extends ToolExecutionContext> {

    /**
     * Execute the plugin by deriving the required input from the node execution context. Used by node
     * executors that have full workflow execution state available.
     */
    public abstract R execute(C config, NodeExecutionContext context);

    /**
     * Execute the plugin using an invocation-scoped tool context.
     */
    public abstract R execute(C config, T context);
}
