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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.model;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.ModelRegistry;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.model.Model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ModelRegistryTest {

    private final ModelRegistry registry = new ModelRegistry();

    @Test
    void shouldClearAllModels() {
        registry.registerModel("a", mock(Model.class));

        registry.clear();

        assertFalse(registry.hasModel("a"));
        assertTrue(registry.getRegisteredModelIds().isEmpty());
    }

    @Test
    void shouldExposeRegisteredModelIds() {
        registry.registerModel("a", mock(Model.class));
        registry.registerModel("b", mock(Model.class));

        assertTrue(registry.getRegisteredModelIds().containsAll(java.util.List.of("a", "b")));
    }

    @Test
    void shouldRegisterAndRetrieveModel() {
        final var model = mock(Model.class);
        registry.registerModel("m1", model);

        assertTrue(registry.getModel("m1").isPresent());
        assertSame(model, registry.getModel("m1").orElseThrow());
    }

    @Test
    void shouldReportHasModel() {
        registry.registerModel("m1", mock(Model.class));

        assertTrue(registry.hasModel("m1"));
        assertFalse(registry.hasModel("nope"));
    }

    @Test
    void shouldReturnEmptyForUnknownModel() {
        assertFalse(registry.getModel("unknown").isPresent());
    }
}
