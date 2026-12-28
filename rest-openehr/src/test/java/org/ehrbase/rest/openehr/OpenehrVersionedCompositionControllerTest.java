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
package org.ehrbase.rest.openehr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import com.nedap.archie.rm.changecontrol.OriginalVersion;
import com.nedap.archie.rm.composition.Composition;
import com.nedap.archie.rm.datavalues.quantity.datetime.DvDateTime;
import com.nedap.archie.rm.ehr.VersionedComposition;
import com.nedap.archie.rm.support.identification.HierObjectId;
import com.nedap.archie.rm.support.identification.ObjectRef;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.ehrbase.api.service.CompositionService;
import org.ehrbase.api.service.EhrService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.RequestContextHolder;

class OpenehrVersionedCompositionControllerTest {

    private static final String CONTEXT_PATH = "https://test.versioned-composition.controller/ehrbase/rest";
    private static final UUID EHR_ID = UUID.fromString("77c7df3a-fe41-41e1-9ccd-f1140c2f54b4");
    private static final UUID COMPOSITION_ID = UUID.fromString("337167e4-f325-47c1-8e9b-e9fb9fd136df");
    private static final ObjectVersionId VERSION_UID =
            new ObjectVersionId(COMPOSITION_ID.toString(), "test-system", "2");

    private final CompositionService mockCompositionService = mock();

    private final OpenehrVersionedCompositionController controller = spy(new OpenehrVersionedCompositionController(
            mock(EhrService.class), mockCompositionService, () -> "test-system"));

    @BeforeEach
    void setUp() {
        doReturn(CONTEXT_PATH).when(controller).getContextPath();
    }

    @AfterEach
    void tearDown() {
        // ensure the context is clean after each test
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void versionedCompositionReturnsUidInETag() {

        VersionedComposition versionedComposition = new VersionedComposition(
                new HierObjectId(COMPOSITION_ID.toString()),
                new ObjectRef<>(new HierObjectId(EHR_ID.toString()), "local", "ehr"),
                new DvDateTime(OffsetDateTime.parse("2024-07-16T15:20:00Z")));
        doReturn(versionedComposition).when(mockCompositionService).getVersionedComposition(EHR_ID, COMPOSITION_ID);

        assertETag(
                controller.retrieveVersionedCompositionByVersionedObjectUid(
                        null, EHR_ID.toString(), COMPOSITION_ID.toString()),
                COMPOSITION_ID.toString());
    }

    @Test
    void versionByVersionUidReturnsVersionUidInETag() {
        mockVersion();

        assertETag(
                controller.retrieveVersionOfCompositionByVersionUid(
                        null, EHR_ID.toString(), COMPOSITION_ID.toString(), VERSION_UID.getValue()),
                VERSION_UID.getValue());
    }

    @Test
    void latestVersionReturnsVersionUidInETag() {
        mockVersion();
        doReturn(2).when(mockCompositionService).getLastVersionNumber(EHR_ID, COMPOSITION_ID);

        assertETag(
                controller.retrieveVersionOfCompositionByTime(null, EHR_ID.toString(), COMPOSITION_ID.toString(), null),
                VERSION_UID.getValue());
    }

    private void mockVersion() {
        OriginalVersion<Composition> version = new OriginalVersion<>();
        version.setUid(VERSION_UID);
        doReturn(Optional.of(version))
                .when(mockCompositionService)
                .getOriginalVersionComposition(EHR_ID, COMPOSITION_ID, 2);
    }

    private static void assertETag(ResponseEntity<?> response, String identifier) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + identifier + "\"");
    }
}
