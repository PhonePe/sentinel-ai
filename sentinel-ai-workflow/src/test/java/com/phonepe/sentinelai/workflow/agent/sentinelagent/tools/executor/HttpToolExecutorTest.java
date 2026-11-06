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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.executor.HttpToolExecutor;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.HttpToolContext;
import com.phonepe.sentinelai.workflow.engine.http.HttpResponse;
import com.phonepe.sentinelai.workflow.engine.node.plugins.HttpPluginExecutor;
import com.phonepe.sentinelai.workflow.models.node.HttpMethod;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.HttpToolDefinition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HttpToolExecutorTest {

    private final HttpPluginExecutor pluginExecutor = mock(HttpPluginExecutor.class);
    private final HttpToolExecutor executor = new HttpToolExecutor(pluginExecutor);
    private final HttpPluginConfig config = HttpPluginConfig.builder()
            .requestSpec(HttpRequestSpec.builder().method(HttpMethod.GET).url("/items/{id}").build()).build();
    private final HttpToolContext context = new HttpToolContext(
                                                                HttpToolDefinition.builder().id("lookup").name("lookup")
                                                                        .description("Look up item")
                                                                        .httpConfig(config).build(),
                                                                JsonUtils.createMapper().createObjectNode().put("id",
                                                                                                                "one"));

    @Test
    void shouldMapHttpFailureToTemporaryToolFailure() {
        when(pluginExecutor.execute(config, context)).thenReturn(
                                                                 HttpResponse.builder().statusCode(503).successful(
                                                                                                                   false)
                                                                         .body("unavailable").build());

        final var result = executor.execute(context);

        assertEquals(ErrorType.TOOL_CALL_TEMPORARY_FAILURE, result.error());
        assertEquals("HTTP call failed with status 503: unavailable", result.response());
    }

    @Test
    void shouldMapThrownExceptionToTemporaryToolFailure() {
        when(pluginExecutor.execute(config, context)).thenThrow(new IllegalStateException("discovery failed"));

        final var result = executor.execute(context);

        assertEquals(ErrorType.TOOL_CALL_TEMPORARY_FAILURE, result.error());
        assertEquals("HTTP call error: discovery failed", result.response());
    }

    @Test
    void shouldReturnSuccessfulResponseBody() {
        when(pluginExecutor.execute(config, context)).thenReturn(
                                                                 HttpResponse.builder().statusCode(200).successful(true)
                                                                         .body("{\"id\":\"one\"}").build());

        final var result = executor.execute(context);

        assertEquals(ErrorType.SUCCESS, result.error());
        assertEquals("{\"id\":\"one\"}", result.response());
        verify(pluginExecutor).execute(config, context);
    }
}
