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

package com.phonepe.sentinelai.workflow.agent.sentinel.model;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelFactoryRegistryTest {

    private static ModelConfig configWithSource(final String modelId) {
        return ModelConfig.builder()
                .source(OpenAIModelSource.builder()
                        .modelId(modelId)
                        .name("gpt-4o")
                        .apiKey("sk-test")
                        .baseUrl("https://api.openai.com")
                        .build())
                .build();
    }

    @Test
    void shouldCreateRuntimeModelViaSupportingFactory() {
        final var created = mock(Model.class);
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(true);
        when(factory.createModel(any())).thenReturn(created);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        assertSame(created, registry.resolveModel(configWithSource(null), mock(Model.class)));
    }

    @Test
    void shouldFallBackToDefaultWhenModelIdNotRegistered() {
        final var defaultModel = mock(Model.class);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of());

        assertSame(defaultModel, registry.resolveModel(configWithSource("absent"), defaultModel));
    }

    @Test
    void shouldResolveByModelIdWhenRegistered() {
        final var preRegistered = mock(Model.class);
        final var defaultModel = mock(Model.class);
        final var modelRegistry = new ModelRegistry();
        modelRegistry.registerModel("shared", preRegistered);
        final var registry = new ModelFactoryRegistry(modelRegistry, Set.of());

        assertSame(preRegistered, registry.resolveModel(configWithSource("shared"), defaultModel));
    }

    @Test
    void shouldReturnDefaultWhenConfigNull() {
        final var defaultModel = mock(Model.class);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of());

        assertSame(defaultModel, registry.resolveModel(null, defaultModel));
    }

    @Test
    void shouldReturnDefaultWhenNoFactorySupportsConfig() {
        final var defaultModel = mock(Model.class);
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(false);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        assertSame(defaultModel, registry.resolveModel(configWithSource(null), defaultModel));
    }

    @Test
    void shouldReturnDefaultWhenSourceNull() {
        final var defaultModel = mock(Model.class);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of());

        assertSame(defaultModel, registry.resolveModel(ModelConfig.builder().build(), defaultModel));
    }

    @Test
    void shouldWrapFactoryFailureAsWorkflowException() {
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(true);
        when(factory.createModel(any())).thenThrow(new RuntimeException("boom"));
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        final var ex = assertThrows(WorkflowException.class,
                                    () -> registry.resolveModel(configWithSource(null), mock(Model.class)));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }
}
