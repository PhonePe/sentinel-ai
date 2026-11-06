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

package com.phonepe.sentinelai.workflow.agent.sentinelagent;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.AgentFactoryHolder;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentFactoryHolderTest {

    @Test
    void shouldDelegateClearCaches() {
        final var holder = new AgentFactoryHolder();
        final var delegate = mock(AgentFactory.class);
        holder.setDelegate(delegate);

        holder.clearCaches();

        verify(delegate).clearCaches();
    }

    @Test
    void shouldDelegateCreateAgentAfterWiring() {
        final var holder = new AgentFactoryHolder();
        final var delegate = mock(AgentFactory.class);
        final WorkflowAgent<Object, Object> agent = mock(WorkflowAgent.class);
        when(delegate.<Object, Object>createAgent(any())).thenReturn(agent);

        holder.setDelegate(delegate);

        assertSame(agent, holder.createAgent(null));
    }

    @Test
    void shouldThrowBeforeDelegateWired() {
        final var holder = new AgentFactoryHolder();

        // Defaults to NullAgentFactory which refuses to create agents.
        assertThrows(WorkflowException.class, () -> holder.createAgent(null));
    }
}
