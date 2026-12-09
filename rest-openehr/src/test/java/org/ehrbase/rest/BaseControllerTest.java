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

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.Charset;
import java.util.concurrent.atomic.AtomicBoolean;
import org.ehrbase.api.audit.CommitAuditHeaders;
import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.springframework.http.HttpHeaders;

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

    @Test
    void commitAuditBindsTheParsedHeadersOnlyForTheCommit() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("openehr-audit-details", "description.value=\"Sent by the test\"");

        String description = BaseController.commitAudit(headers)
                .call(() -> CommitAuditHeaders.SENT.get().description());

        assertThat(description).isEqualTo("Sent by the test");
        assertThat(CommitAuditHeaders.SENT.isBound()).isFalse();
    }

    @Test
    void commitAuditRejectsMalformedHeadersBeforeTheCommit() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("openEHR-VERSION.lifecycle_state", "complete");
        AtomicBoolean committed = new AtomicBoolean();

        assertThatThrownBy(() -> BaseController.commitAudit(headers).run(() -> committed.set(true)))
                .isInstanceOf(InvalidApiParameterException.class);
        assertThat(committed).isFalse();
    }

    @Test
    void commitAuditReadsUtf8HeadersWithEscapes() {
        HttpHeaders headers = new HttpHeaders();
        String sent = "committer.name=\"Weiß \\\"Jr\\\"\"";
        headers.add("openehr-audit-details", new String(sent.getBytes(UTF_8), ISO_8859_1));

        String committerName = BaseController.commitAudit(headers)
                .call(() -> CommitAuditHeaders.SENT.get().committerName());

        assertThat(committerName).isEqualTo("Weiß \"Jr\"");
    }

    /// The container hands over one char per byte the client sent.
    /// ISO-8859-1 text that happens to be valid UTF-8 is read as UTF-8 too (last row).
    @ParameterizedTest
    @CsvSource(textBlock = """
            UTF-8,      Weiß,         Weiß
            UTF-8,      Ștefan Țăran, Ștefan Țăran
            ISO-8859-1, Weiß,         Weiß
            ISO-8859-1, Ã¼,           ü
            """)
    void asUtf8ReadsValidUtf8AndKeepsOtherText(String clientCharset, String sent, String expected) {
        String received = new String(sent.getBytes(Charset.forName(clientCharset)), ISO_8859_1);

        assertThat(BaseController.asUtf8(received)).isEqualTo(expected);
    }

    @Test
    void asUtf8KeepsTextThatWasNotReadFromBytes() {
        assertThat(BaseController.asUtf8("Ștefan Țăran")).isEqualTo("Ștefan Țăran");
    }

    private static void assertRejected(String ifMatch, String expectedMessage) {
        assertThatThrownBy(() -> BaseController.parseIfMatchHeaderValue(ifMatch))
                .isInstanceOf(ValidationException.class)
                .hasMessage(expectedMessage);
    }
}
