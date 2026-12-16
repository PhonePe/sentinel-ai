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

package com.phonepe.sentinelai.workflow.engine.http;

import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import lombok.RequiredArgsConstructor;

/**
 * Default {@link HttpCallExecutor} for library mode.
 *
 * <p>Delegates URL resolution to a {@link ServiceUrlResolver} (e.g. {@link DefaultUrlResolver}) and then
 * makes the actual HTTP call via a plain {@link HttpRequestExecutor} backed by an {@code OkHttpClient}.</p>
 */
@RequiredArgsConstructor
public class OkHttpCallExecutor implements HttpCallExecutor {

    private final HttpRequestExecutor httpRequestExecutor;
    private final ServiceUrlResolver urlResolver;

    @Override
    public HttpResponse execute(final HttpPluginConfig config, final HttpRequestSpec spec) {

        final var resolvedUrl = urlResolver.resolve(config, spec.url(), spec.headers());

        return httpRequestExecutor.execute(spec.toBuilder().url(resolvedUrl).build());
    }
}
