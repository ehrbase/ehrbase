/*
 * Copyright (c) 2026 vitasystems GmbH.
 *
 * This file is part of project EHRbase
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.ehrbase.configuration.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.ehrbase.api.exception.PreconditionFailedException;
import org.ehrbase.api.exception.StateConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class DefaultExceptionHandlerTest {

    private static final String VERSION_UID = "8849182c-82ad-4088-a07f-48ead4180515::test-system::2";

    private final DefaultExceptionHandler handler = new DefaultExceptionHandler();

    @Test
    void preconditionFailedReturnsCurrentVersionInETag() {

        ResponseEntity<Object> response =
                handler.handlePreconditionFailedException(new PreconditionFailedException("outdated", VERSION_UID));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + VERSION_UID + "\"");
    }

    @Test
    void preconditionFailedWithoutKnownVersionHasNoETag() {

        ResponseEntity<Object> response =
                handler.handlePreconditionFailedException(new PreconditionFailedException("outdated"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(response.getHeaders().getETag()).isNull();
    }

    @Test
    void stateConflictReturnsCurrentVersionInETag() {

        ResponseEntity<Object> response =
                handler.handleStateConflictException(new StateConflictException("outdated", VERSION_UID));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + VERSION_UID + "\"");
    }

    @Test
    void stateConflictWithoutKnownVersionHasNoETag() {

        ResponseEntity<Object> response =
                handler.handleStateConflictException(new StateConflictException("already exists"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getETag()).isNull();
    }
}
