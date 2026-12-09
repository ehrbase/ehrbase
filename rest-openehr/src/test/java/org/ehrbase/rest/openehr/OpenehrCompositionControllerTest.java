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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nedap.archie.rm.composition.Composition;
import java.util.Optional;
import java.util.UUID;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class OpenehrCompositionControllerTest {

    private static final String RETURN_IDENTIFIER = PreferReturn.IDENTIFIER.headerValue();

    private static final String CONTEXT_PATH = "https://test.composition.controller/ehrbase/rest";
    private static final String SYSTEM_ID = "test.composition.controller";

    private static final UUID EHR_ID = UUID.fromString("b9c2e2a4-6a8a-4f5c-9b8e-0d0f6a1c2b3d");
    private static final UUID COMPOSITION_ID = UUID.fromString("4f7d5e2c-1b3a-4c6d-8e9f-0a1b2c3d4e5f");
    private static final String BODY = "{\"_type\":\"COMPOSITION\"}";

    private final CompositionService mockCompositionService = mock();

    private final OpenehrCompositionController spyController =
            spy(new OpenehrCompositionController(mockCompositionService, () -> SYSTEM_ID));

    private final Composition composition = new Composition();

    @BeforeEach
    void setUp() {
        Mockito.reset(mockCompositionService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
        doReturn(composition).when(mockCompositionService).buildComposition(any(), eq(CompositionFormat.JSON), any());
    }

    @AfterEach
    void tearDown() {
        HttpRestContext.clear();
    }

    private ResponseEntity<?> create(String accept, String prefer) {
        doReturn(Optional.of(COMPOSITION_ID)).when(mockCompositionService).create(EHR_ID, composition);
        return spyController.createComposition(
                null, null, MediaType.APPLICATION_JSON_VALUE, accept, prefer, EHR_ID.toString(), null, null, BODY);
    }

    private ResponseEntity<?> update(String accept, String prefer) {
        doReturn(Optional.of(COMPOSITION_ID)).when(mockCompositionService).update(eq(EHR_ID), any(), eq(composition));
        return spyController.updateComposition(
                null,
                null,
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
        assertCommonHeaders(response, 1, RETURN_IDENTIFIER);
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
        assertCommonHeaders(response, 1, expectedPreferenceApplied);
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
        assertCommonHeaders(response, 1, PreferReturn.REPRESENTATION.headerValue());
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
        assertCommonHeaders(response, 2, RETURN_IDENTIFIER);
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
        assertCommonHeaders(response, 2, expectedPreferenceApplied);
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
        assertCommonHeaders(response, 2, PreferReturn.REPRESENTATION.headerValue());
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

    private static void assertCommonHeaders(ResponseEntity<?> response, int version, String preferenceApplied) {
        HttpHeaders headers = response.getHeaders();
        assertThat(headers.getLocation())
                .hasToString(CONTEXT_PATH + "/ehr/" + EHR_ID + "/composition/" + COMPOSITION_ID);
        assertThat(headers.getETag()).isEqualTo("\"" + versionUid(version) + "\"");
        assertThat(headers.getFirst(BaseController.PREFERENCE_APPLIED)).isEqualTo(preferenceApplied);
    }
}
