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

package com.phonepe.sentinelai.workflow.engine.agent.model;

import org.apache.commons.lang3.StringUtils;

import lombok.Builder;

/**
 * Generic error representation for workflow agents. Library-agnostic wrapper for agent execution errors.
 *
 * @param errorType Error type/code.
 * @param message   Human-readable error message.
 * @param details   Detailed error information.
 */
@Builder
public record WorkflowAgentError(
        String errorType,
        String message,
        String details
) {

    private static final String SUCCESS_ERROR_TYPE = "SUCCESS";
    private static final String SUCCESS_MESSAGE = "Success";

    /**
     * Whether this represents a successful execution.
     *
     * @return true if no error occurred
     */
    public boolean isSuccess() {
        return SUCCESS_ERROR_TYPE.equals(errorType) || StringUtils.isBlank(errorType);
    }

    /**
     * Create a success error object.
     *
     * @return Success error instance
     */
    public static WorkflowAgentError success() {
        return WorkflowAgentError.builder()
                .errorType(SUCCESS_ERROR_TYPE)
                .message(SUCCESS_MESSAGE)
                .build();
    }

    /**
     * Create an error object.
     *
     * @param errorType Error type
     * @param message   Error message
     * @return Error instance
     */
    public static WorkflowAgentError error(final String errorType, final String message) {
        return WorkflowAgentError.builder()
                .errorType(errorType)
                .message(message)
                .build();
    }

    /**
     * Create an error object with details.
     *
     * @param errorType Error type
     * @param message   Error message
     * @param details   Detailed error information
     * @return Error instance
     */
    public static WorkflowAgentError error(final String errorType, final String message, final String details) {
        return WorkflowAgentError.builder()
                .errorType(errorType)
                .message(message)
                .details(details)
                .build();
    }
}
