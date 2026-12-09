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

import com.nedap.archie.rm.composition.Composition;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.ehrbase.rest.openehr.format.OpenEHRMediaType;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Tag(name = "COMPOSITION")
@SuppressWarnings("java:S107")
public interface CompositionApiSpecification {

    @Operation(
            summary = "Create composition",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#composition-composition-post"),
            responses = {
                @ApiResponse(
                        responseCode = "201",
                        description =
                                "Created, is returned when the COMPOSITION has been successfully created. The COMPOSITION is returned in the body when the <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<version_uid>\"}</code> when it is <code>return=identifier</code>. The composition format follows the <code>Accept</code> header and the <code>format</code> parameter (JSON, XML, FLAT or STRUCTURED).",
                        content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(oneOf = {Composition.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(oneOf = {Composition.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON_VALUE,
                                    schema = @Schema(type = "object")),
                            @Content(
                                    mediaType = OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON_VALUE,
                                    schema = @Schema(type = "object"))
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
    ResponseEntity createComposition(
            String openehrVersion,
            String openehrAuditDetails,
            String contentType,
            String accept,
            String prefer,
            String ehrIdString,
            String templateId,
            @Parameter(
                            description = "Composition format",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"JSON", "XML", "STRUCTURED", "FLAT"}))
                    String format,
            String composition);

    @Operation(
            summary = "Update composition",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#composition-composition-put"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description =
                                "OK, is returned when the COMPOSITION has been successfully updated. The COMPOSITION is returned in the body when the <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<version_uid>\"}</code> when it is <code>return=identifier</code>. The composition format follows the <code>Accept</code> header and the <code>format</code> parameter (JSON, XML, FLAT or STRUCTURED).",
                        content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(oneOf = {Composition.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(oneOf = {Composition.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON_VALUE,
                                    schema = @Schema(type = "object")),
                            @Content(
                                    mediaType = OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON_VALUE,
                                    schema = @Schema(type = "object"))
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
    ResponseEntity updateComposition(
            String openehrVersion,
            String openehrAuditDetails,
            String contentType,
            String accept,
            String prefer,
            String ifMatch,
            String ehrIdString,
            String versionedObjectUidString,
            String templateId,
            @Parameter(
                            description = "Composition format",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"JSON", "XML", "STRUCTURED", "FLAT"}))
                    String format,
            String composition);

    @Operation(
            summary = "Delete composition",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#composition-composition-delete"))
    ResponseEntity deleteComposition(
            String openehrVersion, String openehrAuditDetails, String ehrIdString, String precedingVersionUid);

    @Operation(
            summary = "Get composition at time",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#composition-composition-get"))
    ResponseEntity getComposition(
            String accept,
            String ehrIdString,
            String versionedObjectUid,
            @Parameter(
                            description = "Composition format",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"JSON", "XML", "STRUCTURED", "FLAT"}))
                    String format,
            String versionAtTime);
}
