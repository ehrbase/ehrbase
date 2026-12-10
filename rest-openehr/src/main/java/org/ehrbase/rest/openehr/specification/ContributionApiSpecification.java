/*
 * Copyright (c) 2024 vitasystems GmbH.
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
package org.ehrbase.rest.openehr.specification;

import com.nedap.archie.rm.changecontrol.Contribution;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.ehrbase.openehr.sdk.response.dto.ContributionCreateDto;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Tag(name = "CONTRIBUTION")
@SuppressWarnings("java:S107")
public interface ContributionApiSpecification {

    // The body depends on the Prefer header: none (return=minimal), an IdentifierResponse (return=identifier)
    // or the resource itself (return=representation), so the return type cannot be narrower than ResponseEntity<?>.
    @SuppressWarnings("java:S1452")
    @Operation(
            summary = "Create contribution",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#contribution-contribution-post"),
            responses = {
                @ApiResponse(
                        responseCode = "201",
                        description =
                                "Created, is returned when the CONTRIBUTION has been successfully created. The CONTRIBUTION is returned in the body when the <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<contribution_uid>\"}</code> when it is <code>return=identifier</code>.",
                        content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(oneOf = {Contribution.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(oneOf = {Contribution.class, IdentifierResponse.class}))
                        },
                        headers =
                                @Header(
                                        name = BaseController.PREFERENCE_APPLIED,
                                        description = PreferDocumentation.PREFERENCE_APPLIED_BODY,
                                        schema = @Schema(type = "string"))),
                @ApiResponse(
                        responseCode = "204",
                        description = PreferDocumentation.NO_CONTENT_MINIMAL,
                        content = @Content(schema = @Schema(hidden = true)),
                        headers =
                                @Header(
                                        name = BaseController.PREFERENCE_APPLIED,
                                        description = PreferDocumentation.PREFERENCE_APPLIED_MINIMAL,
                                        schema = @Schema(type = "string")))
            })
    ResponseEntity<?> createContribution(
            String openehrVersion,
            String openehrAuditDetails,
            String contentType,
            String accept,
            String prefer,
            String ehrIdString,
            ContributionCreateDto contribution);

    @Operation(
            summary = "Get contribution by id",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#contribution-contribution-get"))
    ResponseEntity<Contribution> getContribution(
            String openehrVersion,
            String openehrAuditDetails,
            String accept,
            String ehrIdString,
            String contributionUidString);
}
