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

package com.phonepe.sentinelai.workflow.models.options;

import com.fasterxml.jackson.annotation.JsonTypeName;

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.agent.FactList;
import com.phonepe.sentinelai.core.agentmessages.AgentMessage;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.util.List;
import java.util.Objects;

/**
 * Runtime context supplied to an agent workflow node.
 */
@Getter
@EqualsAndHashCode(callSuper = false)
@Jacksonized
@JsonTypeName("AGENT")
public final class AgentNodeExecutionOptions extends NodeExecutionOptions {

    private final AgentRequestMetadata requestMetadata;
    private final List<FactList> facts;
    private final List<AgentMessage> oldMessages;

    @Builder
    public AgentNodeExecutionOptions(final AgentRequestMetadata requestMetadata,
                                     final List<FactList> facts,
                                     final List<AgentMessage> oldMessages) {
        this.requestMetadata = requestMetadata;
        this.facts = List.copyOf(Objects.requireNonNullElseGet(facts, List::of));
        this.oldMessages = List.copyOf(Objects.requireNonNullElseGet(oldMessages, List::of));
    }

    public static AgentNodeExecutionOptions empty() {
        return new AgentNodeExecutionOptions(null, List.of(), List.of());
    }
}
