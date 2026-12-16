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

import com.nedap.archie.rm.ehr.Ehr;
import com.nedap.archie.rm.ehr.EhrStatus;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Tag(name = "EHR")
@SuppressWarnings("java:S107")
public interface EhrApiSpecification {

    // @format:off

    // The body depends on the Prefer header: none (return=minimal), an IdentifierResponse (return=identifier)
    // or the resource itself (return=representation), so the return type cannot be narrower than ResponseEntity<?>.
    @SuppressWarnings("java:S1452")
    @Operation(
            summary = "Create EHR",
            requestBody = @RequestBody(
                    content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = EhrStatus.class))
                    }),
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Created, is returned when the EHR has been successfully created. The new EHR resource is returned in the body when the request's <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<ehr_id>\"}</code> when it is <code>return=identifier</code>, otherwise (<code>return=minimal</code> or no <code>Prefer</code> header) only headers are returned.",
                            content = {
                                    @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(oneOf = {Ehr.class, IdentifierResponse.class}))
                            },
                            headers = @Header(
                                    name = BaseController.PREFERENCE_APPLIED,
                                    description = PreferDocumentation.PREFERENCE_APPLIED_ANY,
                                    schema = @Schema(type = "string"))),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Bad Request, is returned when the request URL or body (if provided) could not be parsed or has invalid content.",
                            content = @Content(schema = @Schema(hidden = true))),
                    @ApiResponse(
                            responseCode = "409",
                            description = "Conflict, Unable to create a new EHR due to a conflict with an already existing EHR with the same subject id, namespace pair, whenever EHR_STATUS is supplied.",
                            content = @Content(schema = @Schema(hidden = true)))
            },
            externalDocs = @ExternalDocumentation(
                    url = "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#tag/EHR/operation/ehr_create"
            ))
    @CommitAuditHeaderDocs
    ResponseEntity<?> createEhr(
            HttpHeaders headers,
            String prefer,
            @Parameter(hidden = true, allowEmptyValue = true) EhrStatus ehrStatusDto);

    // The body depends on the Prefer header: none (return=minimal), an IdentifierResponse (return=identifier)
    // or the resource itself (return=representation), so the return type cannot be narrower than ResponseEntity<?>.
    @SuppressWarnings("java:S1452")
    @Operation(
            summary = "Create EHR with id",
            requestBody =
            @RequestBody(
                    content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = EhrStatus.class))
                    }),
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Created, is returned when the EHR has been successfully created. The new EHR resource is returned in the body when the request's <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<ehr_id>\"}</code> when it is <code>return=identifier</code>, otherwise (<code>return=minimal</code> or no <code>Prefer</code> header) only headers are returned.",
                            content = {
                                    @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(oneOf = {Ehr.class, IdentifierResponse.class}))
                            },
                            headers = @Header(
                                    name = BaseController.PREFERENCE_APPLIED,
                                    description = PreferDocumentation.PREFERENCE_APPLIED_ANY,
                                    schema = @Schema(type = "string"))),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Bad Request, is returned when the request URL or body (if provided) could not be parsed or has invalid content.",
                            content = @Content(schema = @Schema(hidden = true))),
                    @ApiResponse(
                            responseCode = "409",
                            description = "Conflict, Unable to create a new EHR due to a conflict with an already existing EHR with the same subject id, namespace pair, whenever EHR_STATUS is supplied.",
                            content = @Content(schema = @Schema(hidden = true)))
            },
            externalDocs = @ExternalDocumentation(
                    url = "https://specifications.openehr.org/releases/ITS-REST/1.0.3/ehr.html#tag/EHR/operation/ehr_get_by_id"
            ))
    @CommitAuditHeaderDocs
    ResponseEntity<?> createEhrWithId(
            HttpHeaders headers,
            String prefer,
            String ehrIdString,
            EhrStatus ehrStatusDto);

    @Operation(
            summary = "Get EHR by id",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "OK, is returned when the requested EHR resource is successfully retrieved.",
                            content = {
                                    @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = Ehr.class))
                            }),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Not Found, is returned when an EHR with <code>ehr_id</code>  does not exist.",
                            content = @Content(schema = @Schema(hidden = true)))
            },
            externalDocs = @ExternalDocumentation(
                    url = "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#tag/EHR/operation/ehr_get_by_id"
            ))
    ResponseEntity<Ehr> getEhrById(String ehrIdString);

    @Operation(
            summary = "Get EHR summary by subject id and namespace",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "OK, is returned when the requested EHR resource is successfully retrieved.",
                            content = {
                                    @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = Ehr.class))
                            }),
                    @ApiResponse(
                            responseCode = "404",
                            description =
                                    "Not Found, is returned when an EHR with supplied subject parameters does not exist.",
                            content = @Content(schema = @Schema(hidden = true)))
            },
            externalDocs =
            @ExternalDocumentation(
                    url = "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#tag/EHR/operation/ehr_get_by_subject"
            ))
    ResponseEntity<Ehr> getEhrBySubject(String subjectId, String subjectNamespace);

    // @format:on
}
