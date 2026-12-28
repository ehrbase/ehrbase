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
package org.ehrbase.configuration.config.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

import com.nedap.archie.rm.changecontrol.OriginalVersion;
import com.nedap.archie.rm.datavalues.DvText;
import com.nedap.archie.rm.datavalues.quantity.datetime.DvDateTime;
import com.nedap.archie.rm.ehr.EhrStatus;
import com.nedap.archie.rm.generic.AuditDetails;
import com.nedap.archie.rm.generic.PartySelf;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.ehrbase.api.service.EhrService;
import org.ehrbase.configuration.test.EhrbaseConfigurationIntegrationTest;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.OpenehrEhrController;
import org.ehrbase.rest.openehr.OpenehrEhrStatusController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/// Checks the wire format of `Prefer: return=identifier` and the `Preference-Applied` header through Spring's
/// message converters, for resources whose body content type is left to content negotiation.
@EhrbaseConfigurationIntegrationTest
@Import({OpenehrEhrController.class, OpenehrEhrStatusController.class})
class PreferResponseContentNegotiationIT {

    private static final String EHR_PATH = "/rest/openehr/v1/ehr/";
    private static final UUID EHR_ID = UUID.fromString("a6ddec4c-a68a-49ef-963e-3e0bc1970a28");
    private static final String STATUS_VERSION_UID = "8849182c-82ad-4088-a07f-48ead4180515::test-system::2";
    private static final String EHR_STATUS_BODY = """
            {
              "_type": "EHR_STATUS",
              "archetype_node_id": "openEHR-EHR-EHR_STATUS.generic.v1",
              "name": {"value": "EHR Status"},
              "subject": {"_type": "PARTY_SELF"},
              "is_queryable": true,
              "is_modifiable": true
            }""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EhrService ehrService;

    @Test
    void ehrIdentifierAsJson() throws Exception {
        when(ehrService.create(eq(EHR_ID), isNull())).thenReturn(EHR_ID);

        mockMvc.perform(put(EHR_PATH + EHR_ID)
                        .accept(MediaType.APPLICATION_JSON)
                        .header(BaseController.PREFER, "return=identifier"))
                .andExpect(status().isCreated())
                .andExpect(header().string(BaseController.PREFERENCE_APPLIED, "return=identifier"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"uid\": \"" + EHR_ID + "\"}", true));
    }

    @Test
    void ehrIdentifierAsXml() throws Exception {
        when(ehrService.create(eq(EHR_ID), isNull())).thenReturn(EHR_ID);

        mockMvc.perform(put(EHR_PATH + EHR_ID)
                        .accept(MediaType.APPLICATION_XML)
                        .header(BaseController.PREFER, "return=identifier"))
                .andExpect(status().isCreated())
                .andExpect(header().string(BaseController.PREFERENCE_APPLIED, "return=identifier"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(xpath("/identifier/uid").string(EHR_ID.toString()));
    }

    @Test
    void ehrMinimalWithoutPreferHasNoBodyAndNoPreferenceApplied() throws Exception {
        when(ehrService.create(eq(EHR_ID), isNull())).thenReturn(EHR_ID);

        mockMvc.perform(put(EHR_PATH + EHR_ID).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist(BaseController.PREFERENCE_APPLIED))
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/rest/openehr/v1/ehr/" + EHR_ID))
                .andExpect(header().string(HttpHeaders.ETAG, "W/\"" + EHR_ID + "\""))
                .andExpect(content().string(""));
    }

    @Test
    void ehrStatusIdentifierAsJson() throws Exception {
        mockStatusUpdate();

        mockMvc.perform(putEhrStatus(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string(BaseController.PREFERENCE_APPLIED, "return=identifier"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uid").value(STATUS_VERSION_UID));
    }

    @Test
    void ehrStatusIdentifierAsXml() throws Exception {
        mockStatusUpdate();

        mockMvc.perform(putEhrStatus(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(header().string(BaseController.PREFERENCE_APPLIED, "return=identifier"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(xpath("/identifier/uid").string(STATUS_VERSION_UID));
    }

    private static RequestBuilder putEhrStatus(MediaType accept) {
        return put(EHR_PATH + EHR_ID + "/ehr_status")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(accept)
                .header(HttpHeaders.IF_MATCH, "8849182c-82ad-4088-a07f-48ead4180515::test-system::1")
                .header(BaseController.PREFER, "return=identifier")
                .content(EHR_STATUS_BODY);
    }

    private void mockStatusUpdate() {
        ObjectVersionId versionId = new ObjectVersionId(STATUS_VERSION_UID);
        EhrStatus updated = new EhrStatus(
                versionId,
                "openEHR-EHR-EHR_STATUS.generic.v1",
                new DvText("EHR Status"),
                null,
                null,
                null,
                null,
                null,
                new PartySelf(),
                true,
                true,
                null);

        OriginalVersion<EhrStatus> version = new OriginalVersion<>();
        version.setUid(versionId);
        version.setData(updated);
        AuditDetails audit = new AuditDetails();
        audit.setTimeCommitted(new DvDateTime(OffsetDateTime.parse("2026-12-08T12:00:00Z")));
        version.setCommitAudit(audit);

        when(ehrService.updateStatus(eq(EHR_ID), any(), any(), isNull(), isNull()))
                .thenReturn(updated);
        when(ehrService.getEhrStatusAtVersion(EHR_ID, UUID.fromString("8849182c-82ad-4088-a07f-48ead4180515"), 2))
                .thenReturn(Optional.of(version));
    }
}
