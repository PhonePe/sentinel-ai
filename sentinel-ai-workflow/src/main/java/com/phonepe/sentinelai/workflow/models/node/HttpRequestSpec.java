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

package com.phonepe.sentinelai.workflow.models.node;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.Map;

/**
 * HTTP request specification containing all HTTP request properties.
 * Used by both workflow HTTP nodes and agent HTTP tools.
 *
 * @param method      HTTP method (GET, POST, PUT, PATCH, DELETE, HEAD)
 * @param url         URL for the HTTP request
 * @param body        request body content (for POST/PUT/PATCH)
 * @param headers     request headers
 * @param contentType content type (default: application/json)
 */
@Builder(toBuilder = true)
public record HttpRequestSpec(
        @NotNull HttpMethod method,
        String url,
        String body,
        Map<String, String> headers,
        String contentType
) {

    /**
     * Check if this method supports a request body.
     */
    public boolean supportsBody() {

        return method != null && method.supportsBody();
    }
}
