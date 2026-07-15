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

package com.phonepe.sentinelai.workflow.engine;

/**
 * Thrown by any node executor to signal that the node requires external input before the workflow
 * can proceed.
 * <p>
 * The engine catches this, transitions the execution to {@code PAUSED} status, and preserves the
 * current node in {@code currentNodeIds} so that {@code resume()} can pick up from the correct point.
 * The paused node is <strong>not</strong> marked as failed.
 */
public class WaitForInputException extends RuntimeException {

    public WaitForInputException() {
        super("Waiting for external input");
    }

    public WaitForInputException(final String message) {
        super(message);
    }
}
