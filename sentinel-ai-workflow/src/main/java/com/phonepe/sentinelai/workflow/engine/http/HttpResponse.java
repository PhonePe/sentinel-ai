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

import lombok.Builder;

/**
 * Unified HTTP response model used by both HttpNode and HttpTool.
 *
 * @param body         response body as string
 * @param statusCode   HTTP status code
 * @param successful   whether the request was successful (2xx status code)
 * @param errorMessage optional error message if request failed
 */
@Builder
public record HttpResponse(
        String body,
        int statusCode,
        boolean successful,
        String errorMessage
) {
}
