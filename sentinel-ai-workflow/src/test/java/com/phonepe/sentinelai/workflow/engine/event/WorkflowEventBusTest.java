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

package com.phonepe.sentinelai.workflow.engine.event;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WorkflowEventBusTest {

    private static WorkflowEvent startedEvent() {
        return new WorkflowStartedEvent(null, null);
    }

    @Test
    void shouldDispatchToConnectedConsumer() {
        final var bus = new WorkflowEventBus();
        final var received = new ArrayList<WorkflowEvent>();
        bus.connect(received::add);

        final var event = startedEvent();
        bus.notify(event);

        assertEquals(1, received.size());
        assertEquals(event, received.get(0));
    }

    @Test
    void shouldDispatchToMultipleConsumersInOrder() {
        final var bus = new WorkflowEventBus();
        final var order = new ArrayList<String>();
        bus.connect(e -> order.add("first"));
        bus.connect(e -> order.add("second"));

        bus.notify(startedEvent());

        assertEquals(List.of("first", "second"), order);
    }

    @Test
    void shouldExposeUnderlyingSignal() {
        final var bus = new WorkflowEventBus();

        assertNotNull(bus.onEvent());
    }

    @Test
    void shouldIsolateConsumerFailures() {
        final var bus = new WorkflowEventBus();
        final var secondInvoked = new AtomicInteger();
        bus.connect(e -> {
            throw new IllegalStateException("bad consumer");
        });
        bus.connect(e -> secondInvoked.incrementAndGet());

        bus.notify(startedEvent());

        assertEquals(1, secondInvoked.get());
    }

    @Test
    void shouldReturnSelfFromConnectForChaining() {
        final var bus = new WorkflowEventBus();

        assertEquals(bus, bus.connect(e -> {
        }));
    }
}
