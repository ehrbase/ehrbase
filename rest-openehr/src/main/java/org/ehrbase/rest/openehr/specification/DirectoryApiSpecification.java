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

import com.nedap.archie.rm.directory.Folder;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * OpenAPI specification for openEHR REST API DIRECTORY resource.
 */
@Tag(name = "DIRECTORY")
@SuppressWarnings({"unused", "java:S107"})
public interface DirectoryApiSpecification {

    // The body depends on the Prefer header: none (return=minimal), an IdentifierResponse (return=identifier)
    // or the resource itself (return=representation), so the return type cannot be narrower than ResponseEntity<?>.
    @SuppressWarnings("java:S1452")
    @Operation(
            summary = "Create directory",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#directory-directory-post"),
            responses = {
                @ApiResponse(
                        responseCode = "201",
                        description =
                                "Created, is returned when the DIRECTORY has been successfully created. The DIRECTORY is returned in the body when the <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<version_uid>\"}</code> when it is <code>return=identifier</code>.",
                        content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(oneOf = {Folder.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(oneOf = {Folder.class, IdentifierResponse.class}))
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
                                        schema = @Schema(type = "string"))),
                @ApiResponse(responseCode = "400"),
                @ApiResponse(responseCode = "404")
            })
    ResponseEntity<?> createDirectory(
            UUID ehrId,
            String openEhrVersion,
            String openEhrAuditDetails,
            String contentType,
            String accept,
            String prefer,
            Folder folder);

    // The body depends on the Prefer header: none (return=minimal), an IdentifierResponse (return=identifier)
    // or the resource itself (return=representation), so the return type cannot be narrower than ResponseEntity<?>.
    @SuppressWarnings("java:S1452")
    @Operation(
            summary = "Update directory",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#directory-directory-put"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description =
                                "OK, is returned when the DIRECTORY has been successfully updated. The DIRECTORY is returned in the body when the <code>Prefer</code> header value is <code>return=representation</code>, only its identifier <code>{\"uid\": \"<version_uid>\"}</code> when it is <code>return=identifier</code>.",
                        content = {
                            @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(oneOf = {Folder.class, IdentifierResponse.class})),
                            @Content(
                                    mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(oneOf = {Folder.class, IdentifierResponse.class}))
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
                                        schema = @Schema(type = "string"))),
                @ApiResponse(responseCode = "400"),
                @ApiResponse(responseCode = "404"),
                @ApiResponse(responseCode = "412")
            })
    ResponseEntity<?> updateDirectory(
            UUID ehrId,
            ObjectVersionId folderId,
            String contentType,
            String accept,
            String prefer,
            String openEhrVersion,
            String openEhrAuditDetails,
            Folder folder);

    @Operation(
            summary = "Delete directory",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#directory-directory-delete"),
            responses = {
                @ApiResponse(responseCode = "204"),
                @ApiResponse(responseCode = "400"),
                @ApiResponse(responseCode = "404"),
                @ApiResponse(responseCode = "412")
            })
    ResponseEntity<Folder> deleteDirectory(
            UUID ehrId, String openEhrVersion, String openEhrAuditDetails, String accept, ObjectVersionId folderId);

    @Operation(
            summary = "Get folder in directory version",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#directory-directory-get"),
            responses = {@ApiResponse(responseCode = "200"), @ApiResponse(responseCode = "404")})
    ResponseEntity<Folder> getFolderInDirectory(UUID ehrId, ObjectVersionId versionUid, String path, String accept);

    @Operation(
            summary = "Get folder in directory version at time",
            externalDocs =
                    @ExternalDocumentation(
                            url =
                                    "https://specifications.openehr.org/releases/ITS-REST/latest/ehr.html#directory-directory-get-1"),
            responses = {
                @ApiResponse(responseCode = "200"),
                @ApiResponse(responseCode = "204"),
                @ApiResponse(responseCode = "404")
            })
    ResponseEntity<Folder> getFolderInDirectoryVersionAtTime(
            UUID ehrId, String versionAtTime, String path, String accept);
}
