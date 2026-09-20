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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.agent.AgentRequestMetadata;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.ExecutionStatus;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class NodeExecutionOptionsTest {

    @Test
    void shouldRoundTripAgentNodeOptions() throws Exception {
        final var mapper = JsonUtils.createMapper();
        final var context = WorkflowExecutionContext.builder()
                .executionId("execution")
                .status(ExecutionStatus.RUNNING)
                .nodeOptions(Map.of(
                                    "review",
                                    AgentNodeExecutionOptions.builder()
                                            .requestMetadata(AgentRequestMetadata.builder()
                                                    .sessionId("session")
                                                    .build())
                                            .build()))
                .build();

        final var serialized = mapper.writeValueAsString(context);
        final var restored = mapper.readValue(serialized, WorkflowExecutionContext.class);

        final var agentOptions = assertInstanceOf(AgentNodeExecutionOptions.class,
                                                  restored.getNodeOptions().get("review"));
        assertEquals("session", agentOptions.getRequestMetadata().getSessionId());
    }
}
