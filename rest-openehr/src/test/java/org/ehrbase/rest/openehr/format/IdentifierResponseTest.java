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

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/// Pins the wire format of the `Prefer: return=identifier` body, serialized by mappers built like the
/// ones of the application (`JacksonConfiguration`).
class IdentifierResponseTest {

    private static final IdentifierResponse RESPONSE =
            new IdentifierResponse("8849182c-82ad-4088-a07f-48ead4180515::openEHRSys.example.com::3");

    @Test
    void json() throws Exception {
        String json = new Jackson2ObjectMapperBuilder().build().writeValueAsString(RESPONSE);

        assertThat(json).isEqualTo("{\"uid\":\"8849182c-82ad-4088-a07f-48ead4180515::openEHRSys.example.com::3\"}");
    }

    @Test
    void xml() throws Exception {
        XmlMapper xmlMapper =
                new Jackson2ObjectMapperBuilder().createXmlMapper(true).build();
        xmlMapper.configure(ToXmlGenerator.Feature.WRITE_XML_DECLARATION, true);
        String xml = xmlMapper.writeValueAsString(RESPONSE);

        assertThat(xml)
                .isEqualTo(
                        "<?xml version='1.0' encoding='UTF-8'?><identifier><uid>8849182c-82ad-4088-a07f-48ead4180515::openEHRSys.example.com::3</uid></identifier>");
    }
}
