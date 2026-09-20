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

import com.phonepe.sentinelai.core.agentmessages.AgentGenericMessage;
import com.phonepe.sentinelai.core.agentmessages.requests.GenericText;
import com.phonepe.sentinelai.core.model.ModelUsageStats;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentError;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class NodeExecutionMetadataTest {

    @Test
    void shouldRoundTripAgentNodeMetadata() throws Exception {
        final var mapper = JsonUtils.createMapper();
        final var message = new GenericText(
                                            "session",
                                            "run",
                                            AgentGenericMessage.Role.ASSISTANT,
                                            "done");
        final var usage = new ModelUsageStats()
                .incrementRequestTokens(10)
                .incrementResponseTokens(5)
                .incrementTotalTokens(15);
        final var context = WorkflowExecutionContext.builder()
                .executionId("execution")
                .status(ExecutionStatus.COMPLETED)
                .nodeOutputs(Map.of(
                                    "review",
                                    NodeExecutionData.builder()
                                            .data(mapper.createObjectNode().put("answer", "approved"))
                                            .metadata(new AgentNodeExecutionMetadata(
                                                                                         List.of(message),
                                                                                         List.of(message),
                                                                                         usage,
                                                                                         WorkflowAgentError.error(
                                                                                                                  "FAILED",
                                                                                                                  "Review failed")))
                                            .build()))
                .build();

        final var serialized = mapper.writeValueAsString(context);
        final var restored = mapper.readValue(serialized, WorkflowExecutionContext.class);

        final var metadata = assertInstanceOf(
                                                AgentNodeExecutionMetadata.class,
                                                restored.getNodeOutputs().get("review").metadata());
        assertEquals(1, metadata.newMessages().size());
        assertInstanceOf(GenericText.class, metadata.newMessages().get(0));
        assertEquals(15, metadata.usage().getTotalTokens());
        assertEquals("FAILED", metadata.error().errorType());
        assertEquals("Review failed", metadata.error().message());
    }
}
