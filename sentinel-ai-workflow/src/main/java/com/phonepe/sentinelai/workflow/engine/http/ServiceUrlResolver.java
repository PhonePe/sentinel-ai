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

import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import java.util.Map;

/**
 * Abstracts HTTP endpoint resolution so that the HTTP plugin executor can work without a hard dependency
 * on a concrete discovery mechanism.
 *
 * <h3>Implementations</h3>
 * <ul>
 * <li>{@code DefaultUrlResolver} — default used in library mode. Builds URLs directly from
 * {@code httpConfiguration} host/port, or treats the path as a full URL when neither
 * {@code clientId} nor {@code httpConfiguration} is set.</li>
 * <li>Consumer-supplied resolvers — platform implementations that delegate to a service-discovery
 * backend.</li>
 * </ul>
 */
public interface ServiceUrlResolver {

    /**
     * Resolve the complete URL for the given config and path.
     *
     * @param config  the HTTP plugin config (carries clientId / httpConfiguration)
     * @param path    path or full URL from the request spec
     * @param headers routing headers that may influence endpoint selection
     * @return fully-qualified URL string to use for the HTTP call
     */
    String resolve(HttpPluginConfig config, String path, Map<String, String> headers);
}
