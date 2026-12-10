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
package org.ehrbase.rest.openehr.format;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PreferReturnTest {

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "return=minimal|MINIMAL",
                "return=identifier|IDENTIFIER",
                "return=representation|REPRESENTATION",
                "RETURN=Representation|REPRESENTATION",
                "  return = identifier  |IDENTIFIER",
                "return=\"identifier\"|IDENTIFIER",
                "return=\"identi\\fier\"|IDENTIFIER",
                "return=representation; foo=bar|REPRESENTATION",
                "respond-async, return=identifier|IDENTIFIER",
                "return=representation, resolve_refs|REPRESENTATION",
                "return=identifier, return=representation|IDENTIFIER",
                "foo=\"a,b;c\", return=identifier|IDENTIFIER",
                "return=representation; foo=\"a;return=identifier\"|REPRESENTATION",
                "foo=\"a\\\", b\", return=identifier|IDENTIFIER"
            })
    void find(String header, PreferReturn expected) {
        assertThat(PreferReturn.find(header)).contains(expected);
        assertThat(PreferReturn.of(header)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(
            strings = {
                " ",
                "return",
                "return=",
                "return=full",
                "respond-async",
                "wait=10",
                "minimal",
                "return=unknown, return=identifier",
                "return=, return=representation",
                "return, return=identifier",
                "foo=\"a,return=identifier\"",
                "return=\"identifier\\",
                "return=\"identifier\\\"",
                "return=\"identifier\"x",
                "return=\" minimal \""
            })
    void unsupportedDefaultsToMinimal(String header) {
        assertThat(PreferReturn.find(header)).isEmpty();
        assertThat(PreferReturn.of(header)).isEqualTo(PreferReturn.MINIMAL);
    }

    @ParameterizedTest
    @CsvSource({"MINIMAL,return=minimal", "IDENTIFIER,return=identifier", "REPRESENTATION,return=representation"})
    void headerValue(PreferReturn preferReturn, String expected) {
        assertThat(preferReturn.headerValue()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"MINIMAL,false", "IDENTIFIER,true", "REPRESENTATION,true"})
    void hasBody(PreferReturn preferReturn, boolean expected) {
        assertThat(preferReturn.hasBody()).isEqualTo(expected);
    }
}
