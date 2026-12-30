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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.ehrbase.rest.openehr.OpenehrEhrControllerTest.assertSentOnlyDuringTheCommit;
import static org.ehrbase.rest.openehr.OpenehrEhrControllerTest.auditHeaders;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nedap.archie.rm.datavalues.DvText;
import com.nedap.archie.rm.directory.Folder;
import com.nedap.archie.rm.support.identification.HierObjectId;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.ehrbase.api.audit.CommitAuditHeaders;
import org.ehrbase.api.exception.NotAcceptableException;
import org.ehrbase.api.rest.HttpRestContext;
import org.ehrbase.api.service.DirectoryService;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.ehrbase.rest.openehr.format.PreferReturn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.RequestContextHolder;

class OpenehrDirectoryControllerTest {

    private static final String RETURN_IDENTIFIER = PreferReturn.IDENTIFIER.headerValue();

    private static final String CONTEXT_PATH = "https://test.directory.controller/ehrbase/rest";

    private static final UUID EHR_ID = UUID.fromString("0d6c4b3a-2f1e-4d5c-8b7a-9e8f7a6b5c4d");
    private static final String FOLDER_ID = "6a5b4c3d-2e1f-4a0b-9c8d-7e6f5a4b3c2d";
    private static final ObjectVersionId PRECEDING_VERSION = new ObjectVersionId(FOLDER_ID + "::test.system::1");
    private static final String CREATED_VERSION = FOLDER_ID + "::test.system::1";
    private static final String UPDATED_VERSION = FOLDER_ID + "::test.system::2";

    private final DirectoryService mockDirectoryService = mock();

    private final OpenehrDirectoryController spyController = spy(new OpenehrDirectoryController(mockDirectoryService));

    private final AtomicReference<CommitAuditHeaders> sent = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        Mockito.reset(mockDirectoryService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
    }

    @AfterEach
    void tearDown() {
        HttpRestContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private static Folder folder(String versionUid) {
        Folder folder = new Folder();
        folder.setArchetypeNodeId("openEHR-EHR-FOLDER.generic.v1");
        folder.setName(new DvText("root"));
        folder.setUid(new ObjectVersionId(versionUid));
        return folder;
    }

    private ResponseEntity<?> create(String accept, String prefer) {
        Folder input = folder(CREATED_VERSION);
        doReturn(folder(CREATED_VERSION)).when(mockDirectoryService).create(EHR_ID, input);
        return spyController.createDirectory(
                EHR_ID, new HttpHeaders(), MediaType.APPLICATION_JSON_VALUE, accept, prefer, input);
    }

    private ResponseEntity<?> update(String accept, String prefer) {
        Folder input = folder(CREATED_VERSION);
        doReturn(folder(UPDATED_VERSION))
                .when(mockDirectoryService)
                .update(eq(EHR_ID), eq(input), any(ObjectVersionId.class));
        return spyController.updateDirectory(
                EHR_ID,
                new ObjectVersionId("\"" + PRECEDING_VERSION.getValue() + "\""),
                MediaType.APPLICATION_JSON_VALUE,
                accept,
                prefer,
                new HttpHeaders(),
                input);
    }

    @ParameterizedTest
    @CsvSource({"application/json,application/json", "application/xml,application/xml"})
    void createIdentifier(String accept, String expectedContentType) {

        ResponseEntity<?> response = create(accept, RETURN_IDENTIFIER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(CREATED_VERSION));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expectedContentType));
        assertWrittenHeaders(response, CREATED_VERSION, RETURN_IDENTIFIER);
    }

    @ParameterizedTest
    @CsvSource({"application/json,application/json", "application/xml,application/xml"})
    void updateIdentifier(String accept, String expectedContentType) {

        ResponseEntity<?> response = update(accept, RETURN_IDENTIFIER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(UPDATED_VERSION));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expectedContentType));
        assertWrittenHeaders(response, UPDATED_VERSION, RETURN_IDENTIFIER);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"return=minimal", "return=unknown"})
    void createAndUpdateMinimal(String prefer) {

        String expectedApplied = "return=minimal".equals(prefer) ? prefer : null;

        ResponseEntity<?> created = create(MediaType.APPLICATION_JSON_VALUE, prefer);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(created.getBody()).isNull();
        assertWrittenHeaders(created, CREATED_VERSION, expectedApplied);

        ResponseEntity<?> updated = update(MediaType.APPLICATION_JSON_VALUE, prefer);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(updated.getBody()).isNull();
        assertWrittenHeaders(updated, UPDATED_VERSION, expectedApplied);
    }

    @ParameterizedTest
    @ValueSource(strings = {"return=representation", "Return=Representation, resolve_refs"})
    void createAndUpdateRepresentation(String prefer) {

        ResponseEntity<?> created = create(MediaType.APPLICATION_JSON_VALUE, prefer);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody())
                .isInstanceOfSatisfying(
                        Folder.class, f -> assertThat(f.getUid().getValue()).isEqualTo(CREATED_VERSION));
        assertWrittenHeaders(created, CREATED_VERSION, PreferReturn.REPRESENTATION.headerValue());

        ResponseEntity<?> updated = update(MediaType.APPLICATION_JSON_VALUE, prefer);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody())
                .isInstanceOfSatisfying(
                        Folder.class, f -> assertThat(f.getUid().getValue()).isEqualTo(UPDATED_VERSION));
        assertWrittenHeaders(updated, UPDATED_VERSION, PreferReturn.REPRESENTATION.headerValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"return=identifier", "return=representation"})
    void createAndUpdateWithBodyRejectUnsupportedAcceptBeforeWrite(String prefer) {

        assertThatThrownBy(() -> create(MediaType.TEXT_PLAIN_VALUE, prefer)).isInstanceOf(NotAcceptableException.class);
        assertThatThrownBy(() -> update(MediaType.TEXT_PLAIN_VALUE, prefer)).isInstanceOf(NotAcceptableException.class);
        verify(mockDirectoryService, never()).create(any(), any());
        verify(mockDirectoryService, never()).update(any(), any(), any());
    }

    @Test
    void getFolderByVersionUidReturnsETagWithoutLocation() {

        ObjectVersionId versionUid = new ObjectVersionId(CREATED_VERSION);
        doReturn(Optional.of(folder(CREATED_VERSION)))
                .when(mockDirectoryService)
                .get(EHR_ID, versionUid, null);

        ResponseEntity<Folder> response =
                spyController.getFolderInDirectory(EHR_ID, versionUid, null, MediaType.APPLICATION_JSON_VALUE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertCommonHeaders(response, CREATED_VERSION, null);
    }

    @Test
    void getFolderByTimeReturnsETagWithoutLocation() {

        doReturn(Optional.of(folder(CREATED_VERSION)))
                .when(mockDirectoryService)
                .get(EHR_ID, null, null);

        ResponseEntity<Folder> response =
                spyController.getFolderInDirectoryVersionAtTime(EHR_ID, null, null, MediaType.APPLICATION_JSON_VALUE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertCommonHeaders(response, CREATED_VERSION, null);
    }

    @Test
    void getDirectorySendsCommitTimeAsLastModified() {

        ObjectVersionId versionUid = new ObjectVersionId(UPDATED_VERSION);
        Optional<Folder> directory = Optional.of(folder(UPDATED_VERSION));
        doReturn(directory).when(mockDirectoryService).get(EHR_ID, versionUid, null);
        doReturn(directory).when(mockDirectoryService).get(EHR_ID, null, null);
        doReturn(Optional.of(OffsetDateTime.parse("2024-05-06T09:08:09.123+02:00")))
                .when(mockDirectoryService)
                .findCommitTime(EHR_ID, 2);

        String accept = MediaType.APPLICATION_JSON_VALUE;
        assertThat(List.of(
                        spyController.getFolderInDirectory(EHR_ID, versionUid, null, accept),
                        spyController.getFolderInDirectoryVersionAtTime(EHR_ID, null, null, accept)))
                .extracting(r -> r.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED))
                .containsOnly("Mon, 06 May 2024 07:08:09 GMT");
    }

    @Test
    void getSubFolderSendsNoLastModified() {

        Folder subFolder = folder(CREATED_VERSION);
        subFolder.setUid(new HierObjectId(FOLDER_ID));
        doReturn(Optional.of(subFolder)).when(mockDirectoryService).get(EHR_ID, null, "sub");

        ResponseEntity<Folder> response =
                spyController.getFolderInDirectoryVersionAtTime(EHR_ID, null, "sub", MediaType.APPLICATION_JSON_VALUE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isNull();
    }

    private static void assertWrittenHeaders(ResponseEntity<?> response, String versionUid, String preferenceApplied) {
        assertThat(response.getHeaders().getLocation())
                .hasToString(CONTEXT_PATH + "/ehr/" + EHR_ID + "/directory/" + versionUid);
        assertCommonHeaders(response, versionUid, preferenceApplied);
    }

    private static void assertCommonHeaders(ResponseEntity<?> response, String versionUid, String preferenceApplied) {
        HttpHeaders headers = response.getHeaders();
        assertThat(headers.getETag()).isEqualTo("W/\"" + versionUid + "\"");
        assertThat(headers.getFirst(HttpHeaders.LAST_MODIFIED)).isNull();
        assertThat(headers.getFirst(BaseController.PREFERENCE_APPLIED)).isEqualTo(preferenceApplied);
    }

    @Test
    void createDirectoryBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(folder(CREATED_VERSION)))
                .when(mockDirectoryService)
                .create(any(), any());

        spyController.createDirectory(
                EHR_ID,
                auditHeaders(),
                MediaType.APPLICATION_JSON_VALUE,
                MediaType.APPLICATION_JSON_VALUE,
                BaseController.RETURN_MINIMAL,
                folder(CREATED_VERSION));

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void updateDirectoryBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(folder(UPDATED_VERSION)))
                .when(mockDirectoryService)
                .update(any(), any(), any());

        spyController.updateDirectory(
                EHR_ID,
                new ObjectVersionId(PRECEDING_VERSION.getValue()),
                MediaType.APPLICATION_JSON_VALUE,
                MediaType.APPLICATION_JSON_VALUE,
                BaseController.RETURN_MINIMAL,
                auditHeaders(),
                folder(CREATED_VERSION));

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void deleteDirectoryBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(null)).when(mockDirectoryService).delete(any(), any());

        spyController.deleteDirectory(
                EHR_ID, auditHeaders(), MediaType.APPLICATION_JSON_VALUE, new ObjectVersionId(CREATED_VERSION));

        assertSentOnlyDuringTheCommit(sent);
    }

    /// Answers the service call with `result` and remembers the bound `CommitAuditHeaders.SENT`.
    private <T> Answer<T> captureSent(T result) {
        return invocation -> {
            sent.set(CommitAuditHeaders.SENT.get());
            return result;
        };
    }
}
