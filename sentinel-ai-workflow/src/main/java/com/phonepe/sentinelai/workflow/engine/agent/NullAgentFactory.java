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

package com.phonepe.sentinelai.workflow.engine.agent;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import lombok.extern.slf4j.Slf4j;

/**
 * No-op AgentFactory used as the default when no agent backend is configured. Throws a clear error if an
 * agent node is executed without a real AgentFactory being supplied (e.g. SentinelAgentFactory).
 */
@Slf4j
public class NullAgentFactory implements AgentFactory {

    private static final String NOT_CONFIGURED_MESSAGE = "No AgentFactory implementation is configured. "
            + "Supply a SentinelAgentFactory (or another agent factory) to enable agent node execution.";

    @Override
    public void clearCaches() {
        log.debug("NullAgentFactory.clearCaches() called — nothing to clear.");
    }

    @Override
    public <I, O> WorkflowAgent<I, O> createAgent(final AgentPluginConfig config) {
        throw WorkflowException.raise(WorkflowErrorType.AGENT_NOT_CONFIGURED, NOT_CONFIGURED_MESSAGE);
    }
}
