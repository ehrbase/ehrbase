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
import static org.ehrbase.rest.openehr.OpenehrEhrControllerTest.assertSentOnlyDuringTheCommit;
import static org.ehrbase.rest.openehr.OpenehrEhrControllerTest.auditHeaders;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nedap.archie.rm.archetyped.Archetyped;
import com.nedap.archie.rm.archetyped.TemplateId;
import com.nedap.archie.rm.composition.Composition;
import com.nedap.archie.rm.support.identification.ArchetypeID;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.ehrbase.api.audit.CommitAuditHeaders;
import org.ehrbase.api.rest.HttpRestContext;
import org.ehrbase.api.service.CompositionService;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.CompositionFormat;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.StructuredString;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.StructuredStringFormat;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.ehrbase.rest.openehr.format.PreferReturn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.RequestContextHolder;

class OpenehrCompositionControllerTest {

    private static final String RETURN_IDENTIFIER = PreferReturn.IDENTIFIER.headerValue();

    private static final String CONTEXT_PATH = "https://test.composition.controller/ehrbase/rest";
    private static final String SYSTEM_ID = "test.composition.controller";

    private static final UUID EHR_ID = UUID.fromString("b9c2e2a4-6a8a-4f5c-9b8e-0d0f6a1c2b3d");
    private static final UUID COMPOSITION_ID = UUID.fromString("4f7d5e2c-1b3a-4c6d-8e9f-0a1b2c3d4e5f");
    private static final String VERSION_ID = "%s::%s::1".formatted(COMPOSITION_ID, SYSTEM_ID);
    private static final String BODY = "{\"_type\":\"COMPOSITION\"}";

    private final CompositionService mockCompositionService = mock();

    private final OpenehrCompositionController spyController =
            spy(new OpenehrCompositionController(mockCompositionService, () -> SYSTEM_ID));

    private final Composition composition = composition();

    private final AtomicReference<CommitAuditHeaders> sent = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        Mockito.reset(mockCompositionService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
        doReturn(composition).when(mockCompositionService).buildComposition(any(), eq(CompositionFormat.JSON), any());
        doReturn("test.template").when(mockCompositionService).retrieveTemplateId(any());
    }

    @AfterEach
    void tearDown() {
        HttpRestContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private ResponseEntity<?> create(String accept, String prefer) {
        doReturn(Optional.of(COMPOSITION_ID)).when(mockCompositionService).create(EHR_ID, composition);
        return spyController.createComposition(
                new HttpHeaders(),
                MediaType.APPLICATION_JSON_VALUE,
                accept,
                prefer,
                EHR_ID.toString(),
                null,
                null,
                BODY);
    }

    private ResponseEntity<?> update(String accept, String prefer) {
        doReturn(Optional.of(COMPOSITION_ID)).when(mockCompositionService).update(eq(EHR_ID), any(), eq(composition));
        return spyController.updateComposition(
                new HttpHeaders(),
                MediaType.APPLICATION_JSON_VALUE,
                accept,
                prefer,
                "\"%s::%s::1\"".formatted(COMPOSITION_ID, SYSTEM_ID),
                EHR_ID.toString(),
                COMPOSITION_ID.toString(),
                null,
                null,
                BODY);
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "application/json|return=identifier|application/json",
                "application/xml|return=identifier|application/xml",
                "application/openehr.wt.flat.schema+json|return=identifier|application/json",
                "application/json|RETURN=\"identifier\"; foo=bar|application/json"
            })
    void createIdentifier(String accept, String prefer, String expectedContentType) {

        ResponseEntity<?> response = create(accept, prefer);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(versionUid(1)));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expectedContentType));
        assertWrittenHeaders(response, 1, RETURN_IDENTIFIER);
        verifyNoRetrieve();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {"|", "''|", "return=minimal|return=minimal", "return=unknown|"})
    void createMinimal(String prefer, String expectedPreferenceApplied) {

        ResponseEntity<?> response = create(MediaType.APPLICATION_JSON_VALUE, prefer);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        assertWrittenHeaders(response, 1, expectedPreferenceApplied);
        verifyNoRetrieve();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "application/json|JSON",
                "application/xml|XML",
                "application/openehr.wt.flat.schema+json|FLAT",
                "application/openehr.wt.structured.schema+json|STRUCTURED"
            })
    void createRepresentation(String accept, CompositionFormat format) {

        mockRetrieve(1, format);
        ResponseEntity<?> response = create(accept, PreferReturn.REPRESENTATION.headerValue());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(BODY);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(accept));
        assertWrittenHeaders(response, 1, PreferReturn.REPRESENTATION.headerValue());
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "application/json|application/json",
                "application/xml|application/xml",
                "application/openehr.wt.structured.schema+json|application/json"
            })
    void updateIdentifier(String accept, String expectedContentType) {

        ResponseEntity<?> response = update(accept, RETURN_IDENTIFIER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(versionUid(2)));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expectedContentType));
        assertWrittenHeaders(response, 2, RETURN_IDENTIFIER);
        verifyNoRetrieve();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {"|", "''|", "return=minimal|return=minimal"})
    void updateMinimal(String prefer, String expectedPreferenceApplied) {

        ResponseEntity<?> response = update(MediaType.APPLICATION_JSON_VALUE, prefer);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        assertWrittenHeaders(response, 2, expectedPreferenceApplied);
        verifyNoRetrieve();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "application/json|JSON",
                "application/xml|XML",
                "application/openehr.wt.flat.schema+json|FLAT",
                "application/openehr.wt.structured.schema+json|STRUCTURED"
            })
    void updateRepresentation(String accept, CompositionFormat format) {

        mockRetrieve(2, format);
        ResponseEntity<?> response = update(accept, PreferReturn.REPRESENTATION.headerValue());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(BODY);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(accept));
        assertWrittenHeaders(response, 2, PreferReturn.REPRESENTATION.headerValue());
    }

    private void mockRetrieve(int version, CompositionFormat format) {
        Composition retrieved = new Composition();
        doReturn(Optional.of(retrieved)).when(mockCompositionService).retrieve(EHR_ID, COMPOSITION_ID, version);
        doReturn(new StructuredString(BODY, StructuredStringFormat.JSON))
                .when(mockCompositionService)
                .serialize(retrieved, format);
    }

    private void verifyNoRetrieve() {
        verify(mockCompositionService, Mockito.never()).retrieve(any(), any(), any());
        verify(mockCompositionService, Mockito.never()).serialize(any(), any());
    }

    private static String versionUid(int version) {
        return "%s::%s::%d".formatted(COMPOSITION_ID, SYSTEM_ID, version);
    }

    private static void assertWrittenHeaders(ResponseEntity<?> response, int version, String preferenceApplied) {
        assertThat(response.getHeaders().getLocation())
                .hasToString(CONTEXT_PATH + "/ehr/" + EHR_ID + "/composition/" + COMPOSITION_ID);
        assertCommonHeaders(response, version, preferenceApplied);
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isNull();
    }

    private static void assertCommonHeaders(ResponseEntity<?> response, int version, String preferenceApplied) {
        HttpHeaders headers = response.getHeaders();
        assertThat(headers.getETag()).isEqualTo("W/\"" + versionUid(version) + "\"");
        assertThat(headers.getFirst(BaseController.PREFERENCE_APPLIED)).isEqualTo(preferenceApplied);
    }

    @Test
    void createCompositionBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(Optional.of(COMPOSITION_ID)))
                .when(mockCompositionService)
                .create(any(), any());

        spyController.createComposition(
                auditHeaders(), MediaType.APPLICATION_JSON_VALUE, null, null, EHR_ID.toString(), null, null, BODY);

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void updateCompositionBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(Optional.of(COMPOSITION_ID)))
                .when(mockCompositionService)
                .update(any(), any(), any());

        spyController.updateComposition(
                auditHeaders(),
                MediaType.APPLICATION_JSON_VALUE,
                null,
                null,
                VERSION_ID,
                EHR_ID.toString(),
                COMPOSITION_ID.toString(),
                null,
                null,
                BODY);

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void deleteCompositionBindsTheAuditHeadersForTheCommit() {

        doAnswer(captureSent(null)).when(mockCompositionService).delete(any(), any());

        spyController.deleteComposition(auditHeaders(), EHR_ID.toString(), VERSION_ID);

        assertSentOnlyDuringTheCommit(sent);
    }

    @Test
    void deleteCompositionReturnsNextVersionInETag() {

        var response = spyController.deleteComposition(auditHeaders(), EHR_ID.toString(), VERSION_ID);

        String expectedDeletedUid = versionUid(2);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + expectedDeletedUid + "\"");
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isNull();
        assertThat(response.getHeaders().getLocation()).isNull();
    }

    @Test
    void getCompositionReturnsETagAndCommitTimeWithoutLocation() {

        mockRetrieve(1, CompositionFormat.JSON);
        doReturn(Optional.of(OffsetDateTime.parse("2026-01-02T05:04:05+02:00")))
                .when(mockCompositionService)
                .findCommitTime(EHR_ID, COMPOSITION_ID, 1);

        ResponseEntity<?> response = spyController.getComposition(
                MediaType.APPLICATION_JSON_VALUE, EHR_ID.toString(), VERSION_ID, null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(BODY);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertCommonHeaders(response, 1, null);
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED))
                .isEqualTo("Fri, 02 Jan 2026 03:04:05 GMT");
    }

    /// Answers the service call with `result` and remembers the bound `CommitAuditHeaders.SENT`.
    private <T> Answer<T> captureSent(T result) {
        return invocation -> {
            sent.set(CommitAuditHeaders.SENT.get());
            return result;
        };
    }

    private static Composition composition() {
        Archetyped archetypeDetails = new Archetyped();
        archetypeDetails.setArchetypeId(new ArchetypeID("openEHR-EHR-COMPOSITION.report.v1"));
        TemplateId templateId = new TemplateId();
        templateId.setValue("test.template");
        archetypeDetails.setTemplateId(templateId);
        archetypeDetails.setRmVersion("1.0.4");
        Composition composition = new Composition();
        composition.setArchetypeDetails(archetypeDetails);
        return composition;
    }
}
