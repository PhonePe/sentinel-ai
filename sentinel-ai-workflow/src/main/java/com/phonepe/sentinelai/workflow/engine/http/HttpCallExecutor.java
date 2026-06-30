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

/**
 * Abstraction over the HTTP execution layer used by the HTTP plugin executor.
 *
 * <p>This interface decouples the execution strategy from the executor itself, enabling two modes:</p>
 * <ul>
 * <li><b>Library default</b>: {@link OkHttpCallExecutor} — uses a plain {@code OkHttpClient} with a
 * pluggable {@link ServiceUrlResolver} for endpoint resolution.</li>
 * <li><b>Platform</b>: consumer-supplied implementations using per-client factories (with auth
 * interceptors, SSL handling, and discovery built in).</li>
 * </ul>
 */
public interface HttpCallExecutor {

    /**
     * Execute an HTTP call described by the given config and request spec and return the raw response.
     * Implementations must never return {@code null}; use {@code HttpResponse.builder().successful(false)...build()}
     * for error cases.
     *
     * @param config the HTTP plugin configuration (carries clientId / httpConfiguration)
     * @param spec   the fully-built request spec (method, path, headers, body, etc.)
     * @return the HTTP response — never {@code null}
     */
    HttpResponse execute(HttpPluginConfig config, HttpRequestSpec spec);
}
