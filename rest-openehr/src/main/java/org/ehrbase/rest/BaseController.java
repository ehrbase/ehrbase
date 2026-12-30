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
package org.ehrbase.rest;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;

import com.nedap.archie.rm.datavalues.quantity.datetime.DvDateTime;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQueries;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.ehrbase.api.audit.CommitAuditHeaders;
import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.exception.NotAcceptableException;
import org.ehrbase.api.exception.ObjectNotFoundException;
import org.ehrbase.api.exception.ValidationException;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.CompositionFormat;
import org.ehrbase.rest.openehr.format.CompositionRepresentation;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.ehrbase.rest.openehr.format.OpenEHRMediaType;
import org.ehrbase.rest.openehr.format.PreferReturn;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ETag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * This base controller implements the basic functionality for all specific controllers. This
 * includes error handling and utils.
 */
public abstract class BaseController {

    // HTTP Headers

    public static final String OPENEHR_AUDIT_DETAILS = "openehr-audit-details";

    public static final String OPENEHR_VERSION = "openehr-version";

    public static final String PREFER = "Prefer";

    /// @deprecated use [PreferReturn#headerValue()] of [PreferReturn#MINIMAL]
    @Deprecated(forRemoval = true)
    public static final String RETURN_MINIMAL = "return=minimal";

    /// @deprecated use [PreferReturn#headerValue()] of [PreferReturn#REPRESENTATION]
    @Deprecated(forRemoval = true)
    public static final String RETURN_REPRESENTATION = "return=representation";

    public static final String PREFERENCE_APPLIED = "Preference-Applied";

    // Fixed header identifiers
    public static final String CONTENT_TYPE = HttpHeaders.CONTENT_TYPE;
    public static final String ACCEPT = HttpHeaders.ACCEPT;
    public static final String REQ_CONTENT_TYPE = "Client may request content format";
    public static final String REQ_ACCEPT = "Client should specify expected format";
    // response headers
    public static final String RESP_CONTENT_TYPE_DESC = "Format of response";

    public static final String LOCATION = HttpHeaders.LOCATION;
    public static final String ETAG = HttpHeaders.ETAG;
    public static final String LAST_MODIFIED = HttpHeaders.LAST_MODIFIED;

    public static final String IF_MATCH = HttpHeaders.IF_MATCH;
    static final String IF_MATCH_NOT_A_VERSION_UID = "If-Match header [%s] is not a valid version uid";

    // constants of all API resources
    public static final String EHR = "ehr";
    public static final String EHR_STATUS = "ehr_status";
    public static final String VERSIONED_EHR_STATUS = "versioned_ehr_status";
    public static final String VERSIONED_COMPOSITION = "versioned_composition";
    public static final String COMPOSITION = "composition";
    public static final String DIRECTORY = "directory";
    public static final String CONTRIBUTION = "contribution";
    public static final String QUERY = "query";
    public static final String DEFINITION = "definition";
    public static final String TEMPLATE = "template";
    public static final String API_CONTEXT_PATH = "${openehr-api.context-path:/rest/openehr}";
    public static final String API_CONTEXT_PATH_WITH_VERSION = API_CONTEXT_PATH + "/v1";
    public static final String ADMIN_API_CONTEXT_PATH = "${admin-api.context-path:/rest/admin}";

    public String getContextPath() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }

    @Value(API_CONTEXT_PATH_WITH_VERSION)
    protected String apiContextPathWithVersion;

    /**
     * Returns a URI for list of segments.
     * The segments are appended to the base path and encoded to ensure safe usage in a URI.
     *
     * @param pathSegments List of segments to append to the base URL
     * @return URI for the given base URL and segments
     */
    protected URI createLocationUri(String... pathSegments) {
        return UriComponentsBuilder.fromUriString(getContextPath())
                .path(UriUtils.encodePath(apiContextPathWithVersion, "UTF-8"))
                .pathSegment(pathSegments)
                .build()
                .toUri();
    }

    /// A time without a zone is read as UTC.
    protected static Instant toInstant(DvDateTime dateTime) {
        TemporalAccessor value = dateTime.getValue();
        return value.query(TemporalQueries.zone()) != null
                ? ZonedDateTime.from(value).toInstant()
                : LocalDateTime.from(value).toInstant(ZoneOffset.UTC);
    }

    /// Binds the parsed audit headers as `CommitAuditHeaders.SENT` for the call run in the carrier.
    /// Wrap only the service call that commits; malformed headers are rejected before it runs.
    protected static ScopedValue.Carrier commitAudit(HttpHeaders headers) {
        CommitAuditHeaders sent = CommitAuditHeaders.parse(name ->
                headers.getOrEmpty(name).stream().map(BaseController::asUtf8).toList());
        return ScopedValue.where(CommitAuditHeaders.SENT, sent);
    }

    /// Header text in the charset of the client.
    /// The container reads header bytes as ISO-8859-1, so a UTF-8 "ü" arrives as "Ã¼".
    /// Text whose bytes are valid UTF-8 is read as UTF-8; any other text was sent as ISO-8859-1 and is kept.
    public static String asUtf8(String value) {
        if (!ISO_8859_1.newEncoder().canEncode(value)) {
            return value;
        }
        try {
            return UTF_8.newDecoder()
                    .decode(ByteBuffer.wrap(value.getBytes(ISO_8859_1)))
                    .toString();
        } catch (CharacterCodingException _) {
            return value;
        }
    }

    /**
     * Helper to parse an input UUID int string format.
     *
     * @param uuidString to parse
     * @param error      to raise in case the given UUID string is invalid
     * @return uuid      parse from the input <code>uuidString</code>
     * @throws InvalidApiParameterException when the given <code>uuidString</code> is invalid
     */
    protected UUID parseUUID(String uuidString, String error) {
        try {
            return UUID.fromString(uuidString);
        } catch (IllegalArgumentException e) {
            throw new InvalidApiParameterException(error);
        }
    }

    /**
     * Helper to allow string UUID input from controllers, which throws an ObjectNotFound exception
     * when no UUID representation can be created. This case is equal to no matching object.
     *
     * @param ehrIdString Input String representation of the ehrId
     * @return UUID representation of the ehrId
     * @throws ObjectNotFoundException when no UUID can't be created from input
     */
    protected UUID getEhrUuid(String ehrIdString) {
        return extractUUIDFromStringWithError(
                ehrIdString, "ehr", "EHR not found, in fact, only UUID-type IDs are supported");
    }

    /**
     * Helper to allow string UUID input from controllers, which throws an ObjectNotFound exception
     * when no UUID representation can be created. This case is equal to no matching object.
     *
     * @param compositionVersionedObjectUidString Input String representation
     * @return UUID representation
     * @throws ObjectNotFoundException when no UUID can't be created from input
     */
    protected UUID getCompositionVersionedObjectUidString(String compositionVersionedObjectUidString) {
        return extractUUIDFromStringWithError(
                compositionVersionedObjectUidString,
                COMPOSITION,
                "Composition not found, in fact, only UUID-type versionedObjectUids are supported");
    }

    /**
     * Helper to allow string UUID input from controllers, which throws an ObjectNotFound exception
     * when no UUID representation can be created. This case is equal to no matching object.
     *
     * @param compositionVersionedObjectUidString Input String representation
     * @return UUID representation
     * @throws ObjectNotFoundException when no UUID can't be created from input
     */
    protected UUID getContributionVersionedObjectUidString(String compositionVersionedObjectUidString) {
        return extractUUIDFromStringWithError(
                compositionVersionedObjectUidString,
                CONTRIBUTION,
                "Contribution not found, in fact, only UUID-type versionedObjectUids are supported");
    }

    // Internal abstraction layer helper, so calling methods above can invoke with meaningful error
    // messages depending on context.
    private UUID extractUUIDFromStringWithError(String uuidString, String type, String error) {
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidString);
        } catch (IllegalArgumentException e) {
            throw new ObjectNotFoundException(type, error);
        }
        return uuid;
    }

    /**
     * Extracts the {@link CompositionRepresentation} from the REST request's input {@link MediaType} style
     * content type header string and validates them against the given format as {@link CompositionFormat}.
     *
     * @param contentType String representation of REST request's input {@link MediaType} style content type header
     * @param format      String representation of the REST request <code>format</code> parameter that is
     *                    interpreted as an {@link CompositionFormat}
     * @return {@link CompositionFormat} expressing the content type
     * @throws NotAcceptableException when content type or composition format is not supported or the input is invalid
     */
    protected CompositionRepresentation extractCompositionRepresentation(String contentType, String format) {

        final CompositionRepresentation representation;
        try {
            final Optional<CompositionFormat> parsedFormat =
                    Optional.ofNullable(format).filter(s -> !s.isEmpty()).map(CompositionFormat::valueOf);
            final MediaType mediaType = resolveContentType(
                    contentType,
                    MediaType.APPLICATION_JSON,
                    MediaType.APPLICATION_XML,
                    OpenEHRMediaType.APPLICATION_WT_FLAT_SCHEMA_JSON,
                    OpenEHRMediaType.APPLICATION_WT_STRUCTURED_SCHEMA_JSON);

            representation =
                    CompositionRepresentation.selectFromMediaTypeWithFormat(mediaType, parsedFormat.orElse(null));
        } catch (IllegalArgumentException e) {
            throw new NotAcceptableException(
                    "Invalid compositions format [%s] only [XML, JSON, FLAT, STRUCTURED] are supported at the moment"
                            .formatted(format));
        }
        return representation;
    }

    /**
     * Extracts the UUID base from a versioned UID. Or, if
     *
     * @param versionUid  raw versionUid in format <code>[UUID]::[VERSION]</code>
     * @return uuid <code>[UUID]</code> part
     */
    protected UUID extractVersionedObjectUidFromVersionUid(String versionUid) {
        int sepIdx = versionUid.indexOf("::");
        String uuidStr;
        if (sepIdx >= 0) {
            uuidStr = versionUid.substring(0, sepIdx);
        } else {
            uuidStr = versionUid;
        }
        return UUID.fromString(uuidStr);
    }

    protected OptionalInt extractVersionFromVersionUid(String versionUid) {
        // extract the version from string of format "$UUID::$SYSTEM::$VERSION"
        // via making a substring starting at last occurrence of "::" + 2
        int lastOccurrence = versionUid.lastIndexOf("::");
        if (lastOccurrence > 0 && versionUid.indexOf("::") != lastOccurrence) {
            int version = Integer.parseInt(versionUid.substring(lastOccurrence + 2));
            if (version < 1) {
                throw new InvalidApiParameterException("Version can't be zero or negative.");
            }
            return OptionalInt.of(version);
        }
        return OptionalInt.empty();
    }

    /// Value of the `ETag` response header: a weak entity tag `W/"identifier"` (openEHR REST API 1.1.0).
    protected static String weakETag(String identifier) {
        return new ETag(identifier, true).formattedTag();
    }

    /// Strips the optional ETag-style double quotes (RFC 7232) from an `If-Match` header value,
    /// so that both `"value"` and `value` are accepted, and checks that the value has the general
    /// shape of an OBJECT_VERSION_ID: `object_id::creating_system_id::version_tree_id`.
    ///
    /// @param ifMatch raw `If-Match` header value
    /// @return the value without surrounding double quotes
    /// @throws ValidationException if the value is missing, a weak validator (`W/`), the `*` wildcard,
    ///         improperly quoted, or not shaped like an OBJECT_VERSION_ID
    protected static String parseIfMatchHeaderValue(String ifMatch) {
        int length = ifMatch == null ? 0 : ifMatch.length();

        // precondition failed on no content in the header
        if (length == 0) {
            throw new ValidationException("If-Match header is missing or empty");
        }

        // precondition failed if header uses a weak validator
        if (length >= 2 && ifMatch.charAt(0) == 'W' && ifMatch.charAt(1) == '/') {
            throw new ValidationException("If-Match header [%s] must not be a weak validator".formatted(ifMatch));
        }

        int start = 0;
        int end = length;
        // check if the header value is quoted
        if (ifMatch.charAt(0) == '"') {
            // quoted: precondition failed if the end quote is missing
            if (ifMatch.indexOf('"', 1) != length - 1) {
                throw new ValidationException(IF_MATCH_NOT_A_VERSION_UID.formatted(ifMatch));
            }
            start = 1;
            end = length - 1;
            // unquoted - precondition failed if there are other quotes in the header value
        } else if (ifMatch.indexOf('"') >= 0) {
            throw new ValidationException(IF_MATCH_NOT_A_VERSION_UID.formatted(ifMatch));
        }

        // precondition failed if the header is using a wildcard
        if (end - start == 1 && ifMatch.charAt(start) == '*') {
            throw new ValidationException("If-Match header must reference a specific version, '*' is not supported");
        }

        int sep1 = ifMatch.indexOf("::", start);
        int sep2 = ifMatch.indexOf("::", sep1 + 2);
        int sep3 = ifMatch.indexOf("::", sep2 + 2);

        // given the shape: s1::s2::s3
        // for a valid shape the first and second separators are positive and third separator is negative
        // thus we reject cases when:
        // sep1 <= start => no separator or empty s1
        // sep2 <= sep1 + 2 => no second separator, or empty s2
        // sep2 + 2 >= end => no s3
        // sep3 >= 0 => multiple separators
        if (sep1 <= start || sep2 <= sep1 + 2 || sep2 + 2 >= end || sep3 >= 0) {
            throw new ValidationException(IF_MATCH_NOT_A_VERSION_UID.formatted(ifMatch));
        }

        return start == 0 ? ifMatch : ifMatch.substring(start, end);
    }

    /**
     * Resolves the Content-Type based on Accept header. Validates if the given <code>acceptHeader</code> in
     * either <code>application/json</code> or <code>application/xml</code>.
     * In case <code>acceptHeader</code> is given <code>application/json</code> will be selected as a default.
     *
     * @param acceptHeader Accept header value
     * @return Content-Type of the response
     */
    protected MediaType resolveContentType(String acceptHeader) {
        return resolveContentType(acceptHeader, MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML);
    }

    /**
     * Resolves the Content-Type based on Accept header using the supported predicate.
     *
     * @param acceptHeader        Accept header value
     * @param defaultMediaType    Default Content-Type
     * @param supportedMediaTypes supported Content-Types
     * @return Content-Type of the response
     */
    protected MediaType resolveContentType(
            String acceptHeader, MediaType defaultMediaType, MediaType... supportedMediaTypes) {

        return findContentType(acceptHeader, defaultMediaType, supportedMediaTypes)
                .orElseThrow(() -> new InvalidApiParameterException("Wrong Content-Type header in request"));
    }

    private static Optional<MediaType> findContentType(
            String acceptHeader, MediaType defaultMediaType, MediaType... supportedMediaTypes) {

        List<MediaType> mediaTypes = MediaType.parseMediaTypes(acceptHeader);
        if (mediaTypes.isEmpty()) {
            return Optional.of(defaultMediaType);
        }

        MimeTypeUtils.sortBySpecificity(mediaTypes);
        List<MediaType> candidates = Stream.concat(Stream.of(defaultMediaType), Arrays.stream(supportedMediaTypes))
                .toList();
        return mediaTypes.stream()
                .flatMap(type -> candidates.stream()
                        .filter(type::isCompatibleWith)
                        .findFirst()
                        // a wildcard such as */* or application/*+xml is no valid Content-Type
                        .map(candidate -> type.isWildcardType() || type.isWildcardSubtype() ? candidate : type)
                        .stream())
                .findFirst();
    }

    /// Resolves the content type of a write response body. Call it before the write, so an unsupported
    /// `Accept` header is rejected before anything is stored.
    ///
    /// @param prefer raw `Prefer` request header, may be `null`
    /// @param accept raw `Accept` request header, may be `null`
    /// @return the content type, or `null` for `return=minimal`, which has no body and accepts any `Accept`
    /// @throws NotAcceptableException if a body is requested and `accept` allows neither JSON nor XML
    protected MediaType resolveWriteContentType(String prefer, String accept) {
        if (!PreferReturn.of(prefer).hasBody()) {
            return null;
        }
        return findContentType(accept, MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML)
                .orElseThrow(() -> new NotAcceptableException("Accept header allows neither JSON nor XML"));
    }

    /// Builds the response of a `POST` or `PUT` according to the `return` preference of the `Prefer` request
    /// header (openEHR REST API 1.1.0):
    ///
    /// - `return=minimal` (also for an absent header or an unknown value): no body, `minimalStatus`
    /// - `return=identifier`: [IdentifierResponse] `{"uid": "<uid>"}`, `status`
    /// - `return=representation`: the full resource, `status`
    ///
    /// A supported `return` preference sent by the client is confirmed with a `Preference-Applied` header
    /// (RFC 7240).
    ///
    /// @param prefer             raw `Prefer` request header, may be `null`
    /// @param headers            response headers (`Location`, `ETag`, ...), extended by this method
    /// @param status             status of a response with a body
    /// @param minimalStatus      status of a `return=minimal` response
    /// @param uid                identifier returned for `return=identifier`
    /// @param representationType content type of the representation, used only if `headers` do not
    ///                           define one yet, evaluated only for a response with a body; `null`
    ///                           leaves it to content negotiation. The identifier body is XML if the
    ///                           representation is XML, otherwise JSON.
    /// @param representation     full resource returned for `return=representation`, evaluated only then
    /// @return the response
    protected static ResponseEntity<Object> preferResponse(
            String prefer,
            HttpHeaders headers,
            HttpStatus status,
            HttpStatus minimalStatus,
            String uid,
            Supplier<MediaType> representationType,
            Supplier<?> representation) {

        Optional<PreferReturn> requested = PreferReturn.find(prefer);
        PreferReturn applied = requested.orElse(PreferReturn.MINIMAL);
        Object body = null;
        if (applied.hasBody()) {
            body = applied == PreferReturn.IDENTIFIER ? new IdentifierResponse(uid) : representation.get();
        }
        if (body == null) {
            // confirm only a preference the response honours: no body is not the requested representation
            requested.filter(p -> !p.hasBody()).ifPresent(p -> headers.set(PREFERENCE_APPLIED, p.headerValue()));
            return new ResponseEntity<>(headers, minimalStatus);
        }
        requested.ifPresent(p -> headers.set(PREFERENCE_APPLIED, p.headerValue()));

        if (headers.getContentType() == null) {
            Optional.ofNullable(representationType.get())
                    .map(type -> applied == PreferReturn.IDENTIFIER ? identifierType(type) : type)
                    .ifPresent(headers::setContentType);
        }
        return new ResponseEntity<>(body, headers, status);
    }

    private static MediaType identifierType(MediaType representationType) {
        return representationType.isCompatibleWith(MediaType.APPLICATION_XML)
                ? MediaType.APPLICATION_XML
                : MediaType.APPLICATION_JSON;
    }

    /// Like [#preferResponse(String, HttpHeaders, HttpStatus, HttpStatus, String, Supplier, Supplier)], but leaves
    /// the content type of the body to Spring's content negotiation (the `produces` of the mapping).
    protected static ResponseEntity<Object> preferResponse(
            String prefer,
            HttpHeaders headers,
            HttpStatus status,
            HttpStatus minimalStatus,
            String uid,
            Supplier<?> representation) {
        return preferResponse(prefer, headers, status, minimalStatus, uid, () -> null, representation);
    }

    protected static Optional<OffsetDateTime> decodeVersionAtTime(String versionAtTimeParam) {
        return Optional.ofNullable(versionAtTimeParam)
                .filter(StringUtils::isNotBlank)
                // revert application/x-www-form-urlencoded
                .map(s -> s.replace(' ', '+'))
                .map(s -> {
                    try {
                        DvDateTime dvDateTime = new DvDateTime(s);

                        if (dvDateTime.getValue() instanceof OffsetDateTime offsetDateTime) {
                            return offsetDateTime;
                        } else if (dvDateTime.getValue() instanceof LocalDateTime localDateTime) {

                            return localDateTime.atOffset(ZoneOffset.UTC);
                        } else {
                            throw new IllegalArgumentException(
                                    "Value '%s' is not valid for version_at_time parameter. Value must be in the extended ISO 8601 format."
                                            .formatted(versionAtTimeParam));
                        }
                    } catch (DateTimeParseException e) {
                        throw new IllegalArgumentException(
                                "Value '%s' is not valid for version_at_time parameter. Value must be in the extended ISO 8601 format."
                                        .formatted(versionAtTimeParam),
                                e);
                    }
                });
    }
}
