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

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import java.util.Map;
import java.util.Objects;

/**
 * Default {@link ServiceUrlResolver} for library mode.
 *
 * <p>Resolution logic:</p>
 * <ol>
 * <li>If {@code clientId} is set → throws a descriptive error; service discovery is not available
 * outside a platform consumer.</li>
 * <li>If {@code httpConfiguration} is set → builds {@code http(s)://host:port + path} directly from
 * the config fields.</li>
 * <li>Otherwise → returns {@code path} unchanged. Library callers are expected to set a
 * fully-qualified URL directly in {@code requestSpec.url}.</li>
 * </ol>
 */
public class DefaultUrlResolver implements ServiceUrlResolver {

    private static final String CLIENT_ID_NOT_SUPPORTED_MESSAGE = "clientId-based service discovery requires a platform consumer. "
            + "Use httpConfiguration with host/port, or set a fully-qualified URL directly in requestSpec.url.";

    @Override
    public String resolve(
                          final HttpPluginConfig config,
                          final String path,
                          final Map<String, String> headers) {

        if (!StringUtils.isBlank(config.clientId())) {
            throw WorkflowException.raise(WorkflowErrorType.INIT_ERROR, CLIENT_ID_NOT_SUPPORTED_MESSAGE);
        }

        if (!Objects.isNull(config.httpConfiguration())) {
            final var http = config.httpConfiguration();
            final var scheme = http.secure() ? "https" : "http";
            final var hostPart = Objects.isNull(http.port())
                    ? http.host()
                    : http.host() + ":" + http.port();
            final var base = scheme + "://" + hostPart;

            return StringUtils.isBlank(path) ? base : base + path;
        }

        // No clientId and no httpConfiguration — caller put a full URL in requestSpec.url
        return path;
    }
}
