/*
 * Copyright (c) 2019-2024 vitasystems GmbH.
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import com.nedap.archie.rm.composition.Composition;
import java.time.OffsetDateTime;
import java.util.List;
import org.ehrbase.api.exception.InvalidApiParameterException;
import org.ehrbase.api.service.CompositionService;
import org.ehrbase.api.service.TemplateService;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.StructuredString;
import org.ehrbase.openehr.sdk.response.dto.ehrscape.StructuredStringFormat;
import org.ehrbase.openehr.sdk.webtemplate.model.WebTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class OpenehrTemplateControllerTest {

    private static final String CONTEXT_PATH = "https://template.test/ehrbase/rest";
    private static final String SAMPLE_OPT = """
    <?xml version="1.0" encoding="utf-8"?>
    <template xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns="http://schemas.openehr.org/v1">
        <test></test>
    </template>
    """;
    private static final WebTemplate SAMPLE_WEB_TEMPLATE = new WebTemplate();
    private static final String SAMPLE_ID = "test-template";

    private final TemplateService mockTemplateService = mock();

    private final CompositionService mockCompositionService = mock();

    private final OpenehrTemplateController spyController =
            spy(new OpenehrTemplateController(mockTemplateService, mockCompositionService));

    @BeforeEach
    void setUp() {
        Mockito.reset(mockTemplateService, mockCompositionService, spyController);
        doReturn(CONTEXT_PATH).when(spyController).getContextPath();
    }

    private OpenehrTemplateController controller() {
        when(mockTemplateService.create(any())).thenReturn(SAMPLE_ID);
        when(mockTemplateService.findOperationalTemplate(any())).thenReturn(SAMPLE_OPT);
        when(mockTemplateService.findWebTemplate(SAMPLE_ID)).thenReturn(SAMPLE_WEB_TEMPLATE);
        return spyController;
    }

    @ParameterizedTest
    @CsvSource({"application/json", "application/xml"})
    void getTemplatesADL1_4(String accept) {

        var templateDetails = new TemplateService.TemplateDetails(null, SAMPLE_ID, null, null, null);

        when(mockTemplateService.findAllTemplates()).thenReturn(List.of(templateDetails));

        var response = controller().getTemplatesClassic(accept);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE)).containsExactly(accept);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getBody())
                .hasSize(1)
                .allMatch(m -> m.getTemplateId().equals(SAMPLE_ID));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "''|false",
                "return=minimal|false",
                "return=representation|true",
                "Return=\"Representation\", resolve_refs|true"
            })
    void createTemplateADL1_4(String prefer, boolean expectRepresentation) {

        var response = controller().createTemplateClassic(prefer, SAMPLE_OPT);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE))
                .containsExactly(MediaType.APPLICATION_XML_VALUE);
        assertThat(response.getHeaders().get(HttpHeaders.LOCATION))
                .containsExactly(CONTEXT_PATH + "/definition/template/adl1.4/" + SAMPLE_ID);
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"test-template\"");
        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isNull();

        if (expectRepresentation) {
            assertThat(response.getBody()).isEqualTo(SAMPLE_OPT);
        } else {
            assertThat(response.getBody()).isNull();
        }
    }

    @Test
    void createTemplateADL1_4_OPTInvalidError() {

        OpenehrTemplateController controller = controller();
        assertThatThrownBy(() -> controller.createTemplateClassic(null, "not a xml"))
                .isInstanceOf(InvalidApiParameterException.class);
    }

    @Test
    void getTemplateADL1_4_OPT() {

        ResponseEntity<?> response = controller().getTemplateClassic(MediaType.APPLICATION_XML_VALUE, SAMPLE_ID);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE)).containsExactly("application/xml");
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getHeaders().getETag()).isEqualTo("W/\"test-template\"");
        assertThat(response.getBody()).isInstanceOf(String.class).isEqualTo(SAMPLE_OPT);
    }

    @ParameterizedTest
    @CsvSource({"test-template,'Fri, 02 Jan 2026 03:04:05 GMT'", "other-template,"})
    void getTemplateADL1_4_LastModifiedIsCreationTimeIfKnown(String storedTemplateId, String expected) {

        var details = new TemplateService.TemplateDetails(
                null, storedTemplateId, OffsetDateTime.parse("2026-01-02T05:04:05+02:00"), null, null);
        when(mockTemplateService.findAllTemplates()).thenReturn(List.of(details));

        ResponseEntity<?> response = controller().getTemplateClassic(MediaType.APPLICATION_XML_VALUE, SAMPLE_ID);

        assertThat(response.getHeaders().getFirst(HttpHeaders.LAST_MODIFIED)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"application/json", "application/openehr.wt+json"})
    void getTemplateADL1_4_WebTemplate(String accept) {

        ResponseEntity<?> response = controller().getTemplateClassic(accept, SAMPLE_ID);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE)).containsExactly(accept);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getBody()).isInstanceOf(WebTemplate.class).isEqualTo(SAMPLE_WEB_TEMPLATE);
    }

    @ParameterizedTest
    @CsvSource({
        "application/xml",
        "application/json",
        "application/openehr.wt.structured.schema+json",
        "application/openehr.wt.flat.schema+json"
    })
    void getTemplateExample(String accept) {

        Composition composition = new Composition();
        StructuredString structuredString = new StructuredString("\"string\"", StructuredStringFormat.JSON);

        doReturn(composition).when(mockTemplateService).buildExample(SAMPLE_ID);
        doReturn(structuredString).when(mockCompositionService).serialize(any(), any());

        ResponseEntity<?> response = controller().getTemplateExample(accept, SAMPLE_ID, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE)).containsExactly(accept);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getBody()).isEqualTo("\"string\"");
    }

    @ParameterizedTest
    @CsvSource({"application/json", "application/openehr.wt+json"})
    void getWebTemplate(String accept) {

        ResponseEntity<?> response = controller().getWebTemplate(accept, SAMPLE_ID);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.CONTENT_TYPE)).containsExactly(accept);
        assertThat(response.getHeaders().getLocation()).isNull();
        assertThat(response.getHeaders().containsHeader("Deprecated")).isTrue();
        assertThat(response.getHeaders().containsHeader("Link")).isTrue();
        assertThat(response.getBody()).isInstanceOf(WebTemplate.class).isEqualTo(SAMPLE_WEB_TEMPLATE);
    }

    @Test
    void templateADL2NotImplemented() {

        OpenehrTemplateController controller = controller();
        assertThat(controller.getTemplatesNew(null).getStatusCode()).isEqualTo(HttpStatus.NOT_IMPLEMENTED);
        assertThat(controller.createTemplateNew(null, null, null, null, null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_IMPLEMENTED);
        assertThat(controller.getTemplatesNew(null).getStatusCode()).isEqualTo(HttpStatus.NOT_IMPLEMENTED);
    }
}
