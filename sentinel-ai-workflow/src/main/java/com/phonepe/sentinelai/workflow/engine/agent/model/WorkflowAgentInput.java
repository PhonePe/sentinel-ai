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

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.agent.FactList;
import com.phonepe.sentinelai.core.agentmessages.AgentMessage;

import lombok.Builder;

import java.util.List;
import java.util.Map;

/**
 * Generic input for workflow agents. Library-agnostic wrapper for agent input data.
 *
 * @param <T>             Input request type
 * @param request         The actual request data to process.
 * @param metadata        Additional metadata for the request.
 * @param sessionId       Session identifier for conversation continuity (optional).
 * @param context         Additional context or facts to provide to the agent (optional).
 * @param requestMetadata request identity and session metadata (optional)
 * @param facts           explicit facts to provide to the agent (optional)
 * @param oldMessages     explicit conversation history (optional)
 */
@Builder
public record WorkflowAgentInput<T>(
        T request,
        Map<String, Object> metadata,
        String sessionId,
        Map<String, Object> context,
        AgentRequestMetadata requestMetadata,
        List<FactList> facts,
        List<AgentMessage> oldMessages
) {

}
