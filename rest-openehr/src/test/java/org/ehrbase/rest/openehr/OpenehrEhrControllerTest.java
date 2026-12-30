/*
 * Copyright (c) 2019-2024 vitasystems GmbH.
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import com.nedap.archie.rm.ehr.Ehr;
import com.nedap.archie.rm.ehr.EhrStatus;
import com.nedap.archie.rm.support.identification.HierObjectId;
import com.nedap.archie.rm.support.identification.ObjectRef;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.ehrbase.api.audit.CommitAuditHeaders;
import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.exception.ObjectNotFoundException;
import org.ehrbase.api.service.EhrService;
import org.ehrbase.api.service.SystemService;
import org.ehrbase.openehr.sdk.util.rmconstants.RmConstants;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.ehrbase.rest.openehr.format.PreferReturn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.RequestContextHolder;

class OpenehrEhrControllerTest {

    private static final String CONTEXT_PATH = "https://test.ehr.controller/ehrbase/rest";

    private final EhrService mockEhrService = mock();

    private final OpenehrEhrController spyController = spy(new OpenehrEhrController(mockEhrService));

    @BeforeEach
    void setUp() {
        Mockito.reset(mockEhrService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
    }

    @AfterEach
    void tearDown() {
        // ensure the context is clean after each test
        RequestContextHolder.resetRequestAttributes();
    }

    private OpenehrEhrController controller() {
        return spyController;
    }

    private static Ehr ehr(UUID ehrId, EhrStatus ehrStatus) {
        return new Ehr(
                new HierObjectId("test.ehr.controller"),
                new HierObjectId(ehrId.toString()),
                null,
                null,
                new ObjectRef<>(ehrStatus.getUid(), "local", RmConstants.EHR_STATUS),
                null,
                null,
                null);
    }

    private EhrStatus ehrStatus() {
        return OpenehrEhrStatusControllerTest.ehrStatus(
                new ObjectVersionId(UUID.randomUUID().toString(), "system", "1"), true, true);
    }

    @Test
    // safe: tests the constructor deprecated for removal on purpose, it stays until removed
    @SuppressWarnings("removal")
    void deprecatedConstructorUsesEhrService() {

        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        when(mockEhrService.create(isNull(), any())).thenReturn(ehrId);
        var controller = spy(new OpenehrEhrController(mockEhrService, mock(SystemService.class)));
        doReturn(CONTEXT_PATH).when(controller).getContextPath();

        ResponseEntity<?> response = controller.createEhr(new HttpHeaders(), "return=identifier", null);

        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(ehrId.toString()));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "''|MINIMAL|",
                "return=minimal|MINIMAL|return=minimal",
                "return=representation|REPRESENTATION|return=representation",
                "return=identifier|IDENTIFIER|return=identifier"
            })
    void createEhr(String prefer, PreferReturn expected, String preferenceApplied) {

        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        runCreateTest(ehrId, ehrStatus(), prefer, expected, preferenceApplied, () -> {
            when(mockEhrService.create(isNull(), any())).thenReturn(ehrId);
            return controller().createEhr(new HttpHeaders(), prefer, null);
        });
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "''|MINIMAL|",
                "return=minimal|MINIMAL|return=minimal",
                "return=representation|REPRESENTATION|return=representation",
                "return=identifier|IDENTIFIER|return=identifier"
            })
    void createEhrWithStatus(String prefer, PreferReturn expected, String preferenceApplied) {

        var ehrStatus = ehrStatus();
        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        runCreateTest(ehrId, ehrStatus, prefer, expected, preferenceApplied, () -> {
            when(mockEhrService.create(isNull(), any())).thenReturn(ehrId);
            return controller().createEhr(new HttpHeaders(), prefer, ehrStatus);
        });
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "''|MINIMAL|",
                "return=minimal|MINIMAL|return=minimal",
                "return=representation|REPRESENTATION|return=representation",
                "return=identifier|IDENTIFIER|return=identifier"
            })
    void createEhrWithId(String prefer, PreferReturn expected, String preferenceApplied) {

        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        runCreateTest(ehrId, ehrStatus(), prefer, expected, preferenceApplied, () -> {
            when(mockEhrService.create(eq(ehrId), any())).thenReturn(ehrId);
            return controller().createEhrWithId(new HttpHeaders(), prefer, ehrId.toString(), null);
        });
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "''|MINIMAL|",
                "return=minimal|MINIMAL|return=minimal",
                "return=representation|REPRESENTATION|return=representation",
                "return=identifier|IDENTIFIER|return=identifier"
            })
    void createEhrWithIdIdAndStatus(String prefer, PreferReturn expected, String preferenceApplied) {

        UUID ehrId = UUID.fromString("2eee20ea-67cc-449f-95bc-1dbdf6d3d0c1");
        var ehrStatus = ehrStatus();
        runCreateTest(ehrId, ehrStatus, prefer, expected, preferenceApplied, () -> {
            when(mockEhrService.create(eq(ehrId), any())).thenReturn(ehrId);
            return controller().createEhrWithId(new HttpHeaders(), prefer, ehrId.toString(), ehrStatus);
        });
    }

    /// The audit headers reach the commit as `CommitAuditHeaders.SENT`, bound only for the service call.
    @Test
    void createEhrBindsTheAuditHeadersForTheCommit() {

        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        AtomicReference<CommitAuditHeaders> sent = new AtomicReference<>();
        when(mockEhrService.create(isNull(), any())).thenAnswer(invocation -> {
            sent.set(CommitAuditHeaders.SENT.get());
            return ehrId;
        });

        controller().createEhr(auditHeaders(), "", null);

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void createEhrWithIdBindsTheAuditHeadersForTheCommit() {

        UUID ehrId = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
        AtomicReference<CommitAuditHeaders> sent = new AtomicReference<>();
        when(mockEhrService.create(eq(ehrId), any())).thenAnswer(invocation -> {
            sent.set(CommitAuditHeaders.SENT.get());
            return ehrId;
        });

        controller().createEhrWithId(auditHeaders(), null, ehrId.toString(), null);

        assertSentOnlyDuringTheCommit(sent);
    }

    static HttpHeaders auditHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("openehr-audit-details", "description.value=\"Sent by the test\"");
        return headers;
    }

    static void assertSentOnlyDuringTheCommit(AtomicReference<CommitAuditHeaders> sent) {
        assertThat(sent.get().description()).isEqualTo("Sent by the test");
        assertThat(CommitAuditHeaders.SENT.isBound()).isFalse();
    }

    @Test
    void createEhrWithIdInvalidUUID() {

        OpenehrEhrController controller = controller();
        HttpHeaders headers = new HttpHeaders();
        assertThatThrownBy(() -> controller.createEhrWithId(headers, null, "invalid", null))
                .isInstanceOf(InvalidApiParameterException.class)
                .hasMessage("EHR ID format not a UUID");
    }

    private void runCreateTest(
            UUID ehrId,
            EhrStatus ehrStatus,
            String prefer,
            PreferReturn expected,
            String preferenceApplied,
            Supplier<ResponseEntity<?>> creation) {

        doReturn(ehr(ehrId, ehrStatus)).when(mockEhrService).getEhr(ehrId);

        var response = creation.get();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().get(HttpHeaders.LOCATION)).containsExactly(CONTEXT_PATH + "/ehr/" + ehrId);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + ehrId + "\"");

        var body = response.getBody();
        switch (expected) {
            case REPRESENTATION -> assertResponseDataBody(response, ehrId, ehrStatus);
            case IDENTIFIER -> assertThat(body).isEqualTo(new IdentifierResponse(ehrId.toString()));
            case MINIMAL -> assertThat(body).isNull();
        }

        assertThat(response.getHeaders().getFirst(BaseController.PREFERENCE_APPLIED))
                .isEqualTo(preferenceApplied);
    }

    @Test
    void getEhrByIdInvalidUUID() {

        OpenehrEhrController controller = controller();
        assertThatThrownBy(() -> controller.getEhrById("not a uui"))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("EHR not found, in fact, only UUID-type IDs are supported");
    }

    @Test
    void getEhrByIdNotExist() {

        when(mockEhrService.getEhr(any()))
                .thenThrow(new ObjectNotFoundException(
                        "ehr", "No EHR found with given ID: 46e8518f-e9b7-45de-b214-1588466d71d6"));

        OpenehrEhrController controller = controller();
        assertThatThrownBy(() -> controller.getEhrById("46e8518f-e9b7-45de-b214-1588466d71d6"))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("No EHR found with given ID: 46e8518f-e9b7-45de-b214-1588466d71d6");
    }

    @Test
    void getEhrBy() {

        UUID ehrId = UUID.fromString("0c1f9fce-05bd-4f6f-a558-fc27a2140795");
        var ehrStatus = ehrStatus();

        when(mockEhrService.getEhr(ehrId)).thenReturn(ehr(ehrId, ehrStatus));

        var response = controller().getEhrById(ehrId.toString());
        assertEhrResponseData(response, ehrId, ehrStatus);
    }

    @Test
    void getEhrBySubjectNotFound() {

        when(mockEhrService.findBySubject(any(), any())).thenReturn(Optional.empty());

        OpenehrEhrController controller = controller();
        assertThatThrownBy(() -> controller.getEhrBySubject("test_subject", "some:external:id"))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("No EHR with supplied subject parameters found");
    }

    @Test
    void getEhrBySubject() {

        UUID ehrId = UUID.fromString("d2c04bbd-fbd5-4a39-ade3-848a336037ed");
        var ehrStatusDto = ehrStatus();

        when(mockEhrService.findBySubject("test_subject", "some:external:id")).thenReturn(Optional.of(ehrId));
        when(mockEhrService.getEhr(ehrId)).thenReturn(ehr(ehrId, ehrStatusDto));

        var response = controller().getEhrBySubject("test_subject", "some:external:id");
        assertEhrResponseData(response, ehrId, ehrStatusDto);
    }

    private static void assertEhrResponseData(ResponseEntity<Ehr> response, UUID ehrId, EhrStatus ehrStatus) {

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + ehrId + "\"");
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isNull();

        assertResponseDataBody(response, ehrId, ehrStatus);
    }

    private static void assertResponseDataBody(ResponseEntity<?> response, UUID ehrId, EhrStatus ehrStatus) {
        assertThat(response.getBody()).isInstanceOf(Ehr.class);
        Ehr body = (Ehr) response.getBody();
        assertThat(body.getEhrId().getValue()).isEqualTo(ehrId.toString());
        assertThat(body.getEhrStatus().getId()).isSameAs(ehrStatus.getUid());
    }
}
