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
package org.ehrbase.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.exception.NotAcceptableException;
import org.ehrbase.api.exception.ValidationException;
import org.ehrbase.rest.openehr.format.IdentifierResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class BaseControllerTest {

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
        305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1        ; 305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1"      ; 305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1
        305eb2fd-c228-445c-ada7-5429d852fbb2::some-system.example.org::42 ; 305eb2fd-c228-445c-ada7-5429d852fbb2::some-system.example.org::42
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1.0.1"  ; 305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1.0.1
        """)
    void parseIfMatchHeaderValueAccepts(String ifMatch, String expected) {
        assertThat(BaseController.parseIfMatchHeaderValue(ifMatch)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void parseIfMatchHeaderValueRejectsMissing(String ifMatch) {
        assertRejected(ifMatch, "If-Match header is missing or empty");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
        W/"305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1"
        W/305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1
        """)
    void parseIfMatchHeaderValueRejectsWeakValidator(String ifMatch) {
        assertRejected(ifMatch, "If-Match header [%s] must not be a weak validator".formatted(ifMatch));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
        *
        "*"
        """)
    void parseIfMatchHeaderValueRejectsWildcard(String ifMatch) {
        assertRejected(ifMatch, "If-Match header must reference a specific version, '*' is not supported");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1
        305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1"
        "305eb2fd-c228-445c-ada7-5429d852fbb2"::local.ehrbase.org::1"
        "
        ""
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1", "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::2"
        305eb2fd-c228-445c-ada7-5429d852fbb2
        305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org
        ::local.ehrbase.org::1
        "::local.ehrbase.org::1"
        305eb2fd-c228-445c-ada7-5429d852fbb2::::1
        305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::"
        305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1::2
        "305eb2fd-c228-445c-ada7-5429d852fbb2::local.ehrbase.org::1::2"
        """)
    void parseIfMatchHeaderValueRejectsMalformedVersionUid(String ifMatch) {
        assertRejected(ifMatch, BaseController.IF_MATCH_NOT_A_VERSION_UID.formatted(ifMatch));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"return=minimal", "return=unknown", "respond-async"})
    void preferResponseMinimal(String prefer) {

        ResponseEntity<Object> response = preferResponse(prefer);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        assertThat(response.getHeaders().getContentType()).isNull();
        assertThat(response.getHeaders().getETag()).isEqualTo("\"the-uid\"");
        assertThat(response.getHeaders().getFirst(BaseController.PREFERENCE_APPLIED))
                .isEqualTo("return=minimal".equals(prefer) ? prefer : null);
    }

    @Test
    void preferResponseIdentifier() {

        ResponseEntity<Object> response = preferResponse("return=identifier");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(new IdentifierResponse("the-uid"));
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_XML);
        assertThat(response.getHeaders().getFirst(BaseController.PREFERENCE_APPLIED))
                .isEqualTo("return=identifier");
    }

    @Test
    void preferResponseRepresentation() {

        ResponseEntity<Object> response = preferResponse("Return=Representation, resolve_refs");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo("the-resource");
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_XML);
        assertThat(response.getHeaders().getFirst(BaseController.PREFERENCE_APPLIED))
                .isEqualTo("return=representation");
    }

    @Test
    void preferResponseRepresentationWithoutBodyIsNotConfirmed() {

        ResponseEntity<Object> response = BaseController.preferResponse(
                "return=representation",
                new HttpHeaders(),
                HttpStatus.CREATED,
                HttpStatus.NO_CONTENT,
                "the-uid",
                () -> MediaType.APPLICATION_JSON,
                () -> null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        assertThat(response.getHeaders().containsHeader(BaseController.PREFERENCE_APPLIED))
                .isFalse();
    }

    @Test
    void preferResponseKeepsContentTypeOfHeaders() {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);

        ResponseEntity<Object> response = BaseController.preferResponse(
                "return=representation",
                headers,
                HttpStatus.OK,
                HttpStatus.NO_CONTENT,
                "the-uid",
                () -> MediaType.APPLICATION_XML,
                () -> "the-resource");

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.TEXT_PLAIN);
    }

    @ParameterizedTest
    @CsvSource({
        "return=identifier,application/xml,application/xml",
        "return=identifier,application/openehr.wt.flat.schema+json,application/json",
        "return=representation,application/openehr.wt.flat.schema+json,application/openehr.wt.flat.schema+json"
    })
    void preferResponseContentTypeOfAppliedPreference(String prefer, String representationType, String expected) {

        ResponseEntity<Object> response = BaseController.preferResponse(
                prefer,
                new HttpHeaders(),
                HttpStatus.OK,
                HttpStatus.NO_CONTENT,
                "the-uid",
                () -> MediaType.parseMediaType(representationType),
                () -> "the-resource");

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType(expected));
    }

    @Test
    void preferResponseNegotiatedContentType() {

        ResponseEntity<Object> response = BaseController.preferResponse(
                "return=identifier",
                new HttpHeaders(),
                HttpStatus.OK,
                HttpStatus.NO_CONTENT,
                "the-uid",
                () -> null,
                () -> "the-resource");

        assertThat(response.getHeaders().getContentType()).isNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            ;                                          application/json
            */*;                                       application/json
            application/*;                             application/json
            application/*+json;                        application/json
            application/*+xml;                         application/xml
            application/xml;                           application/xml
            application/*, application/xml;            application/xml
            text/plain, application/*;                 application/json
            """)
    void resolveContentTypeReplacesWildcardByDefault(String accept, String expected) {

        MediaType contentType = new BaseController() {}.resolveContentType(accept);

        assertThat(contentType).isEqualTo(MediaType.parseMediaType(expected));
    }

    @Test
    void resolveContentTypeRejectsUnsupported() {

        BaseController controller = new BaseController() {};

        assertThatThrownBy(() -> controller.resolveContentType("text/plain"))
                .isInstanceOf(InvalidApiParameterException.class);
    }

    @ParameterizedTest
    @CsvSource(
            nullValues = "null",
            value = {
                "return=identifier,     null,             application/json",
                "return=representation, application/xml,  application/xml",
                "return=representation, application/*,    application/json",
                "return=identifier,     application/*+xml, application/xml",
                "return=minimal,        text/plain,       null",
                "null,                  text/plain,       null"
            })
    void resolveWriteContentType(String prefer, String accept, String expected) {

        MediaType contentType = new BaseController() {}.resolveWriteContentType(prefer, accept);

        assertThat(contentType).isEqualTo(expected == null ? null : MediaType.parseMediaType(expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {"return=identifier", "return=representation"})
    void resolveWriteContentTypeRejectsUnsupportedAcceptAsNotAcceptable(String prefer) {

        BaseController controller = new BaseController() {};

        assertThatThrownBy(() -> controller.resolveWriteContentType(prefer, "text/plain"))
                .isInstanceOf(NotAcceptableException.class);
    }

    private static ResponseEntity<Object> preferResponse(String prefer) {
        HttpHeaders headers = new HttpHeaders();
        headers.setETag("\"the-uid\"");
        return BaseController.preferResponse(
                prefer,
                headers,
                HttpStatus.CREATED,
                HttpStatus.NO_CONTENT,
                "the-uid",
                () -> MediaType.APPLICATION_XML,
                () -> {
                    if (!prefer.toLowerCase().contains("representation")) {
                        throw new AssertionError("representation must only be resolved when requested");
                    }
                    return "the-resource";
                });
    }

    private static void assertRejected(String ifMatch, String expectedMessage) {
        assertThatThrownBy(() -> BaseController.parseIfMatchHeaderValue(ifMatch))
                .isInstanceOf(ValidationException.class)
                .hasMessage(expectedMessage);
    }
}
