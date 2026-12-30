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
package org.ehrbase.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.ehrbase.jooq.pg.Tables.TEMPLATE_STORE;

import com.nedap.archie.rm.composition.Composition;
import com.nedap.archie.rm.datavalues.DvText;
import com.nedap.archie.rm.ehr.EhrStatus;
import com.nedap.archie.rm.generic.PartySelf;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.ehrbase.api.service.SystemService;
import org.ehrbase.test.ServiceIntegrationTest;
import org.ehrbase.util.UuidGenerator;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/// Rolled back, because the template row has no valid content.
@ServiceIntegrationTest
@Transactional
class CompositionRepositoryIT {

    @Autowired
    EhrRepository ehrRepository;

    @Autowired
    CompositionRepository compositionRepository;

    @Autowired
    SystemService systemService;

    @Autowired
    DSLContext context;

    private final UUID ehrId = UuidGenerator.randomUUID();
    private final UUID compositionId = UuidGenerator.randomUUID();

    @BeforeEach
    void createComposition() {
        UUID templateId = UuidGenerator.randomUUID();
        context.insertInto(TEMPLATE_STORE)
                .set(TEMPLATE_STORE.ID, templateId)
                .set(TEMPLATE_STORE.TEMPLATE_ID, "template-" + templateId)
                .set(TEMPLATE_STORE.CONTENT, "")
                .set(TEMPLATE_STORE.CREATION_TIME, OffsetDateTime.now())
                .execute();
        ehrRepository.commit(ehrId, ehrStatus(), null, null);
        compositionRepository.commit(ehrId, composition(), null, null, templateId);
    }

    @Test
    void findsCommitTimeOfEachVersion() {
        OffsetDateTime creation =
                compositionRepository.findCommitTime(ehrId, compositionId, 1).orElseThrow();
        assertThat(creation).isCloseTo(OffsetDateTime.now(), within(1, ChronoUnit.MINUTES));

        compositionRepository.delete(ehrId, compositionId, 1, null, null);

        assertThat(compositionRepository.findCommitTime(ehrId, compositionId, 1))
                .contains(creation);
        assertThat(compositionRepository.findCommitTime(ehrId, compositionId, 2))
                .hasValueSatisfying(deletion -> assertThat(deletion).isAfter(creation));
        assertThat(compositionRepository.findCommitTime(ehrId, compositionId, 3))
                .isEmpty();
    }

    private Composition composition() {
        Composition composition = new Composition();
        composition.setUid(new ObjectVersionId(compositionId.toString(), systemService.getSystemId(), "1"));
        composition.setArchetypeNodeId("openEHR-EHR-COMPOSITION.test.v1");
        composition.setName(new DvText("Test"));
        return composition;
    }

    private EhrStatus ehrStatus() {
        EhrStatus status = new EhrStatus();
        status.setUid(new ObjectVersionId(ehrId.toString(), systemService.getSystemId(), "1"));
        status.setArchetypeNodeId("openEHR-EHR-EHR_STATUS.generic.v1");
        status.setName(new DvText("EHR Status"));
        status.setSubject(new PartySelf(null));
        status.setModifiable(true);
        status.setQueryable(true);
        return status;
    }
}
