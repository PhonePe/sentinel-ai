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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.ModelFactoryRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.ModelRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.WorkflowModelFactory;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelFactoryRegistryTest {

    private static void assertFactoryFailureWrapped(final Exception cause) {
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(true);
        when(factory.createModel(any())).thenThrow(cause);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        final var error = assertThrows(WorkflowException.class,
                                       () -> registry.resolveModel(configWithSource(null), null),
                                       cause.getClass().getSimpleName());

        assertEquals(WorkflowErrorType.INTERNAL_ERROR, error.getErrorType());
        assertSame(cause, error.getCause());
        assertEquals("Internal workflow error: " + cause.getMessage(), error.getMessage());
    }

    private static ModelConfig configWithSource(final String modelId) {
        return ModelConfig.builder()
                .protocol(ModelProtocol.CHAT_COMPLETIONS)
                .source(OpenAIModelSource.builder()
                        .modelId(modelId)
                        .name("gpt-4o")
                        .apiKey("sk-test")
                        .baseUrl("https://api.openai.com")
                        .build())
                .build();
    }

    @Test
    void shouldCreateModelViaSupportingFactory() {
        final var created = mock(Model.class);
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(true);
        when(factory.createModel(any())).thenReturn(created);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        assertSame(created, registry.resolveModel(configWithSource(null), mock(Model.class)));
    }

    @Test
    void shouldFailWhenModelIdIsNotRegistered() {
        final var defaultModel = mock(Model.class);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of());

        final var exception = assertThrows(WorkflowException.class,
                                           () -> registry.resolveModel(configWithSource("absent"), defaultModel));
        assertEquals(WorkflowErrorType.INVALID_INPUT, exception.getErrorType());
    }

    @Test
    void shouldFailWhenNoFactorySupportsConfig() {
        final var defaultModel = mock(Model.class);
        final var factory = mock(WorkflowModelFactory.class);
        when(factory.supports(any())).thenReturn(false);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of(factory));

        final var exception = assertThrows(WorkflowException.class,
                                           () -> registry.resolveModel(configWithSource(null), defaultModel));
        assertEquals(WorkflowErrorType.INVALID_INPUT, exception.getErrorType());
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
    void shouldReturnDefaultWhenSourceNull() {
        final var defaultModel = mock(Model.class);
        final var registry = new ModelFactoryRegistry(new ModelRegistry(), Set.of());

        assertSame(defaultModel, registry.resolveModel(ModelConfig.builder().build(), defaultModel));
    }

    @Test
    void shouldWrapAllFactoryFailuresAsInternalErrorsWithOriginalCause() {
        assertAll("Factory failures use the same error handling regardless of exception type",
                  () -> assertFactoryFailureWrapped(new RuntimeException("boom")),
                  () -> assertFactoryFailureWrapped(new IllegalArgumentException("Invalid endpoint")),
                  () -> assertFactoryFailureWrapped(WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                                                            "Unsupported protocol")));
    }
}
