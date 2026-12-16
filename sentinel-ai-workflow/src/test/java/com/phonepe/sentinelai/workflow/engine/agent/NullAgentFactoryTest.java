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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NullAgentFactoryTest {

    private final NullAgentFactory factory = new NullAgentFactory();

    @Test
    void shouldBeNoOpOnClearCaches() {
        assertDoesNotThrow(factory::clearCaches);
    }

    @Test
    void shouldThrowWhenCreatingAgent() {
        final var ex = assertThrows(WorkflowException.class, () -> factory.createAgent(null));
        assertEquals(WorkflowErrorType.AGENT_NOT_CONFIGURED, ex.getErrorType());
    }
}
