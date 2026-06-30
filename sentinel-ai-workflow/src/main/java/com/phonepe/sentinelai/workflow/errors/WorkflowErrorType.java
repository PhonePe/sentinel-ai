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

package com.phonepe.sentinelai.workflow.errors;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.errors.SentinelError;

/**
 * Error types raised by the workflow engine. Mirrors the {@link ErrorType} convention from
 * sentinel-ai-core: each constant carries a {@link String#format} template and a retryable flag.
 */
public enum WorkflowErrorType {
    INTERNAL_ERROR("Internal workflow error: %s", true),
    INVALID_INPUT("Invalid input: %s", false),
    VALIDATION_FAILURE("Workflow validation failed: %s", false),
    SERIALIZATION_ERROR("Error serializing object to JSON: %s", true),
    DESERIALIZATION_ERROR("Error deserializing object from JSON: %s", true),
    TEMPLATE_RESOLUTION_FAILURE("Template resolution failed: %s", true),
    AGENT_EXECUTION_FAILURE("Agent execution failed: %s", true),
    HTTP_CALL_FAILURE("HTTP call failed: %s", true),
    AGENT_NOT_CONFIGURED("Agent factory not configured: %s", false),
    INIT_ERROR("Unable to initialize: %s", false);

    private final String message;

    private final boolean retryable;

    WorkflowErrorType(final String message, final boolean retryable) {
        this.message = message;
        this.retryable = retryable;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public SentinelError toSentinelError(final String detail) {
        return SentinelError.error(ErrorType.UNKNOWN, this.name() + ": " + detail);
    }
}
