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

import com.phonepe.sentinelai.core.agent.AgentRunContext;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.workflow.models.tools.CustomToolDefinition;

/**
 * Implemented by clients to provide custom tool execution logic inside an agent's toolbox.
 * <p>
 * At startup, one or more {@code CustomToolHandler} implementations are registered with the
 * engine (via the workflow engine builder for the SDK path, or via a Guice
 * {@code Multibinder<CustomToolHandler>} for the server path). When an agent's capability list
 * contains a {@code CUSTOM} capability whose tool definitions reference a matching
 * {@link #getCustomType()}, the engine wires this handler as an
 * {@link com.phonepe.sentinelai.core.tools.ExecutableTool}.
 * <p>
 * Example:
 * <pre>{@code
 * public class SlackNotifyHandler implements CustomToolHandler {
 *
 * @Override
 * public String getCustomType() { return "slack-notify"; }
 *
 * @Override
 *           public ExternalTool.ExternalToolResponse execute(
 *           CustomToolDefinition toolDefinition, String jsonArguments, AgentRunContext<?> runContext) {
 *           // parse jsonArguments, send Slack message, return response
 *           return new ExternalTool.ExternalToolResponse("sent", ErrorType.SUCCESS);
 *           }
 *           }
 *           }</pre>
 */
public interface CustomToolHandler {

    /**
     * Execute the tool logic when the LLM invokes this tool.
     *
     * @param toolDefinition the tool definition from the agent capability config,
     *                       and tool metadata
     * @param jsonArguments  JSON string of the arguments the LLM passed when calling the tool
     * @param runContext     run context of the invoking agent (request metadata, run id); may be null
     * @return an {@link ExternalTool.ExternalToolResponse} with the result string and error type
     */
    ExternalTool.ExternalToolResponse execute(CustomToolDefinition toolDefinition,
                                              String jsonArguments,
                                              AgentRunContext<?> runContext);

    /**
     * Unique string identifier for this handler.
     * Must match {@link CustomToolDefinition#getCustomType()} on every tool definition
     * that this handler is intended to process.
     *
     * @return non-null, non-blank custom type string
     */
    String getCustomType();
}
