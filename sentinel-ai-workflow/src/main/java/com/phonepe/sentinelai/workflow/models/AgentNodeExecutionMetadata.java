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

package com.phonepe.sentinelai.workflow.models;

import com.fasterxml.jackson.annotation.JsonTypeName;

import com.phonepe.sentinelai.core.agentmessages.AgentMessage;
import com.phonepe.sentinelai.core.model.ModelUsageStats;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentError;

import java.util.List;
import java.util.Objects;

/**
 * Conversation and model usage information produced by an agent node.
 */
@JsonTypeName("AGENT")
public record AgentNodeExecutionMetadata(
        List<AgentMessage> newMessages,
        List<AgentMessage> allMessages,
        ModelUsageStats usage,
        WorkflowAgentError error
) implements NodeExecutionMetadata {

    public AgentNodeExecutionMetadata {
        newMessages = List.copyOf(Objects.requireNonNullElseGet(newMessages, List::of));
        allMessages = List.copyOf(Objects.requireNonNullElseGet(allMessages, List::of));
    }
}
