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

package com.phonepe.sentinelai.workflow.engine.agent.model;

import com.phonepe.sentinelai.core.agentmessages.AgentMessage;
import com.phonepe.sentinelai.core.model.ModelUsageStats;

import lombok.Builder;

import java.util.List;
import java.util.Objects;

/**
 * Generic output from workflow agents, including conversation history and model usage.
 *
 * @param <T>         Output data type
 * @param data        The actual output data from the agent. Null if there was an error.
 * @param error       Error information if execution failed. Null if execution was successful.
 * @param newMessages messages generated during this agent invocation.
 * @param allMessages complete conversation history, including the new messages.
 * @param usage       Model usage statistics if available.
 */
@Builder
public record WorkflowAgentOutput<T>(
        T data,
        WorkflowAgentError error,
        List<AgentMessage> newMessages,
        List<AgentMessage> allMessages,
        ModelUsageStats usage
) {

    /**
     * Check if the execution was successful.
     *
     * @return true if no error occurred
     */
    public boolean isSuccess() {
        return Objects.isNull(error) || error.isSuccess();
    }
}
