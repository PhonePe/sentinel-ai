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

import lombok.Getter;

/**
 * Runtime exception raised by the workflow engine. Carries a {@link WorkflowErrorType} so that
 * consumers can react to specific failure classes, while remaining consistent with the
 * sentinel-ai error conventions.
 */
@Getter
public class WorkflowException extends RuntimeException {

    private final WorkflowErrorType errorType;

    private WorkflowException(final WorkflowErrorType errorType, final String message, final Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
    }

    public static WorkflowException propagate(final WorkflowErrorType errorType,
                                              final Throwable cause,
                                              final Object... args) {
        return new WorkflowException(errorType, String.format(errorType.getMessage(), args), cause);
    }

    public static WorkflowException raise(final WorkflowErrorType errorType, final Object... args) {
        return new WorkflowException(errorType, String.format(errorType.getMessage(), args), null);
    }
}
