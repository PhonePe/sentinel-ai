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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.errors.ErrorType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowExceptionTest {

    @Test
    void errorTypeShouldConvertToSentinelError() {
        final var sentinelError = WorkflowErrorType.AGENT_EXECUTION_FAILURE.toSentinelError("detail");

        assertNotNull(sentinelError);
        assertEquals(ErrorType.UNKNOWN, sentinelError.getErrorType());
    }

    @Test
    void errorTypeShouldExposeMessageTemplateAndRetryableFlag() {
        assertEquals("Invalid input: %s", WorkflowErrorType.INVALID_INPUT.getMessage());
        assertFalse(WorkflowErrorType.INVALID_INPUT.isRetryable());
        assertTrue(WorkflowErrorType.INTERNAL_ERROR.isRetryable());
    }

    @Test
    void shouldBeRuntimeException() {
        final var ex = WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR, "x");

        assertTrue(ex instanceof RuntimeException);
    }

    @Test
    void shouldPropagateWithCauseAndFormattedMessage() {
        final var cause = new IllegalStateException("boom");
        final var ex = WorkflowException.propagate(WorkflowErrorType.HTTP_CALL_FAILURE, cause, "timeout");

        assertEquals(WorkflowErrorType.HTTP_CALL_FAILURE, ex.getErrorType());
        assertEquals("HTTP call failed: timeout", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void shouldRaiseWithFormattedMessageAndNoCause() {
        final var ex = WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, "bad graph");

        assertEquals(WorkflowErrorType.VALIDATION_FAILURE, ex.getErrorType());
        assertEquals("Workflow validation failed: bad graph", ex.getMessage());
        assertNull(ex.getCause());
    }
}
