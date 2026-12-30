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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nedap.archie.rm.changecontrol.Contribution;
import com.nedap.archie.rm.datavalues.quantity.datetime.DvDateTime;
import com.nedap.archie.rm.generic.AuditDetails;
import com.nedap.archie.rm.support.identification.HierObjectId;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.exception.NotAcceptableException;
import org.ehrbase.api.rest.HttpRestContext;
import org.ehrbase.api.service.ContributionService;
import org.ehrbase.openehr.sdk.response.dto.ContributionCreateDto;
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
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.RequestContextHolder;

class OpenehrContributionControllerTest {

    private static final String RETURN_IDENTIFIER = PreferReturn.IDENTIFIER.headerValue();

    private static final String CONTEXT_PATH = "https://test.contribution.controller/ehrbase/rest";

    private static final UUID EHR_ID = UUID.fromString("1e2d3c4b-5a6f-4e7d-8c9b-0a1f2e3d4c5b");
    private static final UUID CONTRIBUTION_ID = UUID.fromString("0826851c-c4c2-4d61-92b9-410fb8275ff0");

    private final ContributionService mockContributionService = mock();

    private final OpenehrContributionController spyController =
            spy(new OpenehrContributionController(mockContributionService));

    private final ContributionCreateDto input = new ContributionCreateDto();

    @BeforeEach
    void setUp() {
        Mockito.reset(mockContributionService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
        doReturn(CONTRIBUTION_ID).when(mockContributionService).commitContribution(EHR_ID, input);
    }

    @AfterEach
    void tearDown() {
        HttpRestContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private ResponseEntity<?> create(String accept, String prefer) {
        return spyController.createContribution(
                null, null, MediaType.APPLICATION_JSON_VALUE, accept, prefer, EHR_ID.toString(), input);
    }

    @ParameterizedTest
    @CsvSource({"application/json,application/json", "application/xml,application/xml"})
    void createIdentifier(String accept, String expectedContentType) {

        ResponseEntity<?> response = create(accept, RETURN_IDENTIFIER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse(CONTRIBUTION_ID.toString()));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expectedContentType));
        assertCommonHeaders(response, RETURN_IDENTIFIER);
        verify(mockContributionService, never()).getContribution(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"return=minimal", "return=unknown"})
    void createMinimal(String prefer) {

        ResponseEntity<?> response = create(MediaType.APPLICATION_JSON_VALUE, prefer);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        assertCommonHeaders(response, "return=minimal".equals(prefer) ? prefer : null);
        verify(mockContributionService, never()).getContribution(any(), any());
    }

    @Test
    void createRepresentation() {

        Contribution contribution = new Contribution();
        contribution.setUid(new HierObjectId(CONTRIBUTION_ID.toString()));
        doReturn(contribution).when(mockContributionService).getContribution(EHR_ID, CONTRIBUTION_ID);

        ResponseEntity<?> response =
                create(MediaType.APPLICATION_JSON_VALUE, PreferReturn.REPRESENTATION.headerValue());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(contribution);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertCommonHeaders(response, PreferReturn.REPRESENTATION.headerValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"return=identifier", "return=representation"})
    void createWithBodyRejectsUnsupportedAcceptBeforeCommit(String prefer) {

        assertThatThrownBy(() -> create(MediaType.TEXT_PLAIN_VALUE, prefer)).isInstanceOf(NotAcceptableException.class);
        verify(mockContributionService, never()).commitContribution(any(), any());
    }

    @Test
    void createMinimalIgnoresUnsupportedAccept() {

        ResponseEntity<?> response = create(MediaType.TEXT_PLAIN_VALUE, "return=minimal");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertCommonHeaders(response, "return=minimal");
    }

    @Test
    void getContributionReturnsETagAndCommitTimeWithoutLocation() {

        AuditDetails audit = new AuditDetails();
        audit.setTimeCommitted(new DvDateTime(OffsetDateTime.parse("2026-01-02T05:04:05+02:00")));
        Contribution contribution = new Contribution();
        contribution.setAudit(audit);
        doReturn(contribution).when(mockContributionService).getContribution(EHR_ID, CONTRIBUTION_ID);

        ResponseEntity<Contribution> response =
                spyController.getContribution(null, null, null, EHR_ID.toString(), CONTRIBUTION_ID.toString());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"" + CONTRIBUTION_ID + "\"");
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED))
                .isEqualTo("Fri, 02 Jan 2026 03:04:05 GMT");
    }

    private static void assertCommonHeaders(ResponseEntity<?> response, String preferenceApplied) {
        HttpHeaders headers = response.getHeaders();
        assertThat(headers.getLocation())
                .hasToString(CONTEXT_PATH + "/ehr/" + EHR_ID + "/contribution/" + CONTRIBUTION_ID);
        assertThat(headers.getETag()).isEqualTo("W/\"" + CONTRIBUTION_ID + "\"");
        assertThat(headers.getFirst(BaseController.PREFERENCE_APPLIED)).isEqualTo(preferenceApplied);
        assertThat(headers.getFirst(HttpHeaders.LAST_MODIFIED)).isNull();
    }

    @Test
    void createContributionChecksTheSystemIdsBeforeTheCommit() {

        create(MediaType.APPLICATION_JSON_VALUE, null);

        InOrder order = inOrder(mockContributionService);
        order.verify(mockContributionService).checkSystemIds(input);
        order.verify(mockContributionService).commitContribution(EHR_ID, input);
    }

    @Test
    void createContributionCommitsNothingWhenASystemIdDiffers() {

        doThrow(new InvalidApiParameterException("system_id differs"))
                .when(mockContributionService)
                .checkSystemIds(any());

        assertThatThrownBy(() -> create(MediaType.APPLICATION_JSON_VALUE, null))
                .isInstanceOf(InvalidApiParameterException.class);
        verify(mockContributionService, never()).commitContribution(any(), any());
    }
}
