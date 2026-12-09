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
package org.ehrbase.rest.openehr;

import static org.ehrbase.api.rest.HttpRestContext.EHR_ID;
import static org.ehrbase.api.rest.HttpRestContext.TEMPLATE_ID;
import static org.springframework.web.util.UriComponentsBuilder.fromPath;

import com.nedap.archie.rm.archetyped.Locatable;
import com.nedap.archie.rm.composition.Composition;
import com.nedap.archie.rm.support.identification.ObjectId;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import jakarta.annotation.Nullable;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.ehrbase.api.exception.InternalServerException;
import org.ehrbase.api.exception.ObjectNotFoundException;
import org.ehrbase.api.exception.PreconditionFailedException;
import org.ehrbase.api.rest.HttpRestContext;
import org.ehrbase.api.service.CompositionService;
import org.ehrbase.api.service.SystemService;
import org.ehrbase.api.util.LocatableUtils;
import org.ehrbase.openehr.sdk.response.dto.CompositionResponseData;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.StructuredString;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.format.CompositionRepresentation;
import org.ehrbase.rest.openehr.format.OpenEHRMediaType;
import org.ehrbase.rest.openehr.specification.CompositionApiSpecification;
import org.ehrbase.rest.util.InternalResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for /composition resource as part of the EHR sub-API of the openEHR REST API
 */
@ConditionalOnMissingBean(name = "primaryopenehrcompositioncontroller")
@RestController
@RequestMapping(
        path = BaseController.API_CONTEXT_PATH_WITH_VERSION + "/ehr",
        produces = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_XML_VALUE,
            OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON_VALUE,
            OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON_VALUE
        })
public class OpenehrCompositionController extends BaseController implements CompositionApiSpecification {

    private final CompositionService compositionService;

    private final SystemService systemService;

    @Autowired
    public OpenehrCompositionController(CompositionService compositionService, SystemService systemService) {
        this.compositionService = Objects.requireNonNull(compositionService);
        this.systemService = systemService;
    }

    @PostMapping(
            value = "/{ehr_id}/composition",
            consumes = {
                MediaType.APPLICATION_JSON_VALUE,
                MediaType.APPLICATION_XML_VALUE,
                OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON_VALUE,
                OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON_VALUE
            })
    @ResponseStatus(value = HttpStatus.CREATED)
    @Override
    public ResponseEntity<?> createComposition(
            @RequestHeader(value = "openEHR-VERSION", required = false) String openehrVersion,
            @RequestHeader(value = "openEHR-AUDIT_DETAILS", required = false) String openehrAuditDetails,
            @RequestHeader(value = CONTENT_TYPE) String contentType,
            @RequestHeader(value = ACCEPT, required = false) String accept,
            @RequestHeader(value = PREFER, required = false) String prefer,
            @PathVariable(value = "ehr_id") String ehrIdString,
            @RequestParam(value = "templateId", required = false) String templateId,
            @RequestParam(value = "format", required = false) String format,
            @RequestBody String composition) {

        var ehrId = getEhrUuid(ehrIdString);

        var requestRepresentation = extractCompositionRepresentation(contentType, format);
        var responseRepresentation = extractCompositionRepresentation(accept, format);

        var compoObj = compositionService.buildComposition(composition, requestRepresentation.format, templateId);
        var compositionUuid = compositionService
                .create(ehrId, compoObj)
                .orElseThrow(() -> new InternalServerException("Failed to create composition"));
        URI uri = createLocationUri(EHR, ehrId.toString(), COMPOSITION, compositionUuid.toString());

        var version = new CompositionVersion(ehrId, compositionUuid, 1);
        return writeResponse(
                prefer,
                HttpStatus.CREATED,
                version,
                uri,
                LocatableUtils.getTemplateId(compoObj),
                responseRepresentation);
    }

    @PutMapping(
            value = "/{ehr_id}/composition/{versioned_object_uid}",
            consumes = {
                MediaType.APPLICATION_JSON_VALUE,
                MediaType.APPLICATION_XML_VALUE,
                OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON_VALUE,
                OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON_VALUE
            })
    @Override
    public ResponseEntity updateComposition(
            String openehrVersion,
            @RequestHeader(value = "openEHR-AUDIT_DETAILS", required = false) String openehrAuditDetails,
            @RequestHeader(value = CONTENT_TYPE, required = false) String contentType,
            @RequestHeader(value = ACCEPT, required = false) String accept,
            @RequestHeader(value = PREFER, required = false) String prefer,
            @RequestHeader(value = IF_MATCH) String ifMatch,
            @PathVariable(value = "ehr_id") String ehrIdString,
            @PathVariable(value = "versioned_object_uid") String versionedObjectUidString,
            @RequestParam(value = "templateId", required = false) String templateId,
            @RequestParam(value = "format", required = false) String format,
            @RequestBody String composition) {

        UUID ehrId = getEhrUuid(ehrIdString);
        UUID versionedObjectUid = getCompositionVersionedObjectUidString(versionedObjectUidString);

        CompositionRepresentation requestRepresentation = extractCompositionRepresentation(contentType, format);
        CompositionRepresentation responseRepresentation = extractCompositionRepresentation(accept, format);

        Composition compoObj =
                compositionService.buildComposition(composition, requestRepresentation.format, templateId);

        // If body already contains a composition uid it must match the {versioned_object_uid} in request url
        Optional<String> inputUuid =
                Optional.of(compoObj).map(Locatable::getUid).map(ObjectId::getValue);
        inputUuid.ifPresent(id -> {
            // TODO currently the this part of the spec is implemented as "the request body's composition version_uid
            // must be compatible to the given versioned_object_uid"
            // TODO it is further unclear what exactly the REST spec's "match" means, see:
            // https://github.com/openEHR/specifications-ITS-REST/issues/83
            if (!versionedObjectUid.equals(extractVersionedObjectUidFromVersionUid(id)))
                throw new PreconditionFailedException(
                        "UUID from input must match given versioned_object_uid in request URL");
        });

        try {
            // If-Match may be sent with or without surrounding double quotes (RFC 7232 ETag form)
            ObjectVersionId ifMatchId = new ObjectVersionId(parseIfMatchHeaderValue(ifMatch));
            String compositionVersionUid = compositionService
                    .update(ehrId, ifMatchId, compoObj)
                    .orElseThrow(() -> new InternalServerException("Failed to create composition"))
                    .toString();

            URI uri = createLocationUri(EHR, ehrId.toString(), COMPOSITION, compositionVersionUid);

            UUID compositionId = extractVersionedObjectUidFromVersionUid(compositionVersionUid);
            int nextVersion = LocatableUtils.uidVersion(ifMatchId).orElseThrow() + 1;
            var version = new CompositionVersion(ehrId, compositionId, nextVersion);
            return writeResponse(
                    prefer,
                    HttpStatus.OK,
                    version,
                    uri,
                    LocatableUtils.getTemplateId(compoObj),
                    responseRepresentation);
        } catch (ObjectNotFoundException e) { // composition not found
            return ResponseEntity.notFound().build();
        } // composition input not parsable / buildable -> bad request handled by BaseController class
    }

    /// Builds the response of a `POST` or `PUT` of the written composition `version`, and registers its rest
    /// context.
    private ResponseEntity<?> writeResponse(
            String prefer,
            HttpStatus status,
            CompositionVersion version,
            URI uri,
            @Nullable String templateId,
            CompositionRepresentation responseRepresentation) {

        registerRestContext(version.ehrId(), version.compositionId(), version.version(), templateId);
        String versionUid = versionUid(version.compositionId(), version.version());
        return preferResponse(
                prefer,
                compositionHeaders(versionUid, uri),
                status,
                HttpStatus.NO_CONTENT,
                versionUid,
                () -> responseRepresentation.mediaType,
                () -> compositionService
                        .serialize(
                                retrieveComposition(version.ehrId(), version.compositionId(), version.version()),
                                responseRepresentation.format)
                        .getValue());
    }

    @DeleteMapping("/{ehr_id}/composition/{preceding_version_uid}")
    @ResponseStatus(value = HttpStatus.NO_CONTENT)
    @Override
    public ResponseEntity deleteComposition(
            @RequestHeader(value = "openEHR-VERSION", required = false) String openehrVersion,
            @RequestHeader(value = "openEHR-AUDIT_DETAILS", required = false) String openehrAuditDetails,
            @PathVariable(value = "ehr_id") String ehrIdString,
            @PathVariable(value = "preceding_version_uid") String precedingVersionUid) {
        UUID ehrId = getEhrUuid(ehrIdString);

        HttpHeaders headers = new HttpHeaders();

        // prepare header data

        try { // the actual deleting
            // precedingVersionUid needs to be checked already
            ObjectVersionId targetObjId = new ObjectVersionId(precedingVersionUid);
            compositionService.delete(ehrId, targetObjId);

            // set next deleted version
            int version = LocatableUtils.uidVersion(targetObjId).orElseThrow();
            int nextVersion = version + 1;
            targetObjId.getVersionTreeId().setValue(String.valueOf(nextVersion));
            URI uri = createLocationUri(EHR, ehrId.toString(), COMPOSITION, targetObjId.getValue());

            headers.setLocation(uri);
            headers.setETag("\"" + targetObjId.getValue() + "\"");
            headers.setLastModified(ZonedDateTime.of(LocalDateTime.now(), ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli());

            UUID compositionUid = UUID.fromString(targetObjId.getObjectId().getValue());

            HttpRestContext.register(
                    EHR_ID,
                    ehrId,
                    HttpRestContext.LOCATION,
                    getLocationUrl(compositionUid, ehrId, version),
                    TEMPLATE_ID,
                    compositionService.retrieveTemplateId(compositionUid));

            return ResponseEntity.noContent().headers(headers).build();
        } catch (ObjectNotFoundException e) {
            // if composition not available at all --> 404
            throw new ObjectNotFoundException(
                    COMPOSITION,
                    "No EHR with the supplied ehr_id or no COMPOSITION with the supplied " + "preceding_version_uid.");
        }
    }

    private String versionUid(UUID compositionId, int version) {
        return new ObjectVersionId(compositionId.toString(), systemService.getSystemId(), Integer.toString(version))
                .getValue();
    }

    private String getLocationUrl(UUID versionedObjectUid, UUID ehrId, int version) {
        if (version == 0) {
            version = compositionService.getLastVersionNumber(ehrId, versionedObjectUid);
        }

        return fromPath("/{ehrSegment}/{ehrId}/{compositionSegment}/{compositionId}::{nodeName}::{version}")
                .build(EHR, ehrId.toString(), COMPOSITION, versionedObjectUid, systemService.getSystemId(), version)
                .toString();
    }

    /**
     * This mapping combines both GETs "/{ehr_id}/composition/{version_uid}" (via overlapping path)
     * and "/{ehr_id}/composition/{versioned_object_uid}{?version_at_time}" (here). This is necessary
     * because of the overlapping paths. Both mappings are specified to behave almost the same, so
     * this solution works in this case.
     */
    @GetMapping("/{ehr_id}/composition/{versioned_object_uid}")
    @Override
    public ResponseEntity getComposition(
            @RequestHeader(value = ACCEPT, required = false) String accept,
            @PathVariable(value = "ehr_id") String ehrIdString,
            @PathVariable(value = "versioned_object_uid") String versionedObjectUid,
            @RequestParam(value = "format", required = false) String format,
            @RequestParam(value = "version_at_time", required = false) String versionAtTime) {

        UUID ehrId = getEhrUuid(ehrIdString);

        CompositionRepresentation responseRepresentation = extractCompositionRepresentation(accept, format);

        // Note: Since this method can be called by another mapping as "almost overloaded" function some parameters
        // might be semantically named wrong in that case. E.g. versionedObjectUid can contain a versionUid.
        // Note: versionUid should be of format "uuid::domain::version", versionObjectUid of format "uuid"
        UUID compositionUid = extractVersionedObjectUidFromVersionUid(
                versionedObjectUid); // extracts UUID from long or short notation

        int version = extractVersionFromVersionUid(versionedObjectUid)
                .orElseGet(() -> getVersionByTimestamp(versionAtTime, compositionUid)
                        .orElseGet(() -> compositionService.getLastVersionNumber(ehrId, compositionUid)));

        if (compositionService.isDeleted(ehrId, compositionUid, version)) {
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        }

        URI uri = createLocationUri(EHR, ehrId.toString(), COMPOSITION, versionedObjectUid);

        InternalResponse<CompositionResponseData> respData =
                buildCompositionResponseData(ehrId, compositionUid, version, responseRepresentation, uri);

        return Optional.ofNullable(respData.getResponseData().getValue())
                .map(body -> ResponseEntity.ok().headers(respData.getHeaders()).body(body))
                .orElse(ResponseEntity.noContent()
                        .headers(respData.getHeaders())
                        .build());
    }

    private OptionalInt getVersionByTimestamp(String versionAtTime, UUID compositionUid) {
        return decodeVersionAtTime(versionAtTime)
                .map(t -> compositionService.getVersionByTimestamp(compositionUid, t))
                .map(OptionalInt::of)
                .orElseGet(OptionalInt::empty);
    }

    /**
     * Builds the response of a GET: the composition in the requested representation and its headers.
     *
     * @param ehrId                  ID of the affected EHR
     * @param compositionId          ID of the composition
     * @param version                version of the composition
     * @param responseRepresentation Response Content-Type and {@link org.ehrbase.openehr.sdk.response.dto.ehrscape.CompositionFormat}
     *                               the response should be delivered in, as given by request
     * @param uri                    Location of resource
     * @return the composition data (the body of the response) and the headers
     */
    private InternalResponse<CompositionResponseData> buildCompositionResponseData(
            UUID ehrId, UUID compositionId, int version, CompositionRepresentation responseRepresentation, URI uri) {

        HttpHeaders respHeaders = compositionHeaders(versionUid(compositionId, version), uri);

        Composition composition = retrieveComposition(ehrId, compositionId, version);
        StructuredString ss = compositionService.serialize(composition, responseRepresentation.format);
        respHeaders.setContentType(responseRepresentation.mediaType);

        registerRestContext(ehrId, compositionId, version, LocatableUtils.getTemplateId(composition));

        return new InternalResponse<>(new CompositionResponseData(ss.getValue(), ss.getFormat()), respHeaders);
    }

    private static HttpHeaders compositionHeaders(String versionUid, URI uri) {
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(uri);
        headers.setETag("\"" + versionUid + "\"");
        // TODO should be VERSION.commit_audit.time_committed.value which is not implemented yet - mock for now
        headers.setLastModified(123124442);
        return headers;
    }

    private void registerRestContext(UUID ehrId, UUID compositionId, int version, @Nullable String templateId) {
        HttpRestContext.register(
                EHR_ID,
                ehrId,
                HttpRestContext.LOCATION,
                getLocationUrl(compositionId, ehrId, version),
                TEMPLATE_ID,
                templateId);
    }

    private Composition retrieveComposition(UUID ehrId, UUID compositionId, int version) {
        return compositionService
                .retrieve(ehrId, compositionId, version)
                .orElseThrow(() -> new ObjectNotFoundException(COMPOSITION, "Couldn't retrieve composition"));
    }

    private record CompositionVersion(UUID ehrId, UUID compositionId, int version) {}
}
