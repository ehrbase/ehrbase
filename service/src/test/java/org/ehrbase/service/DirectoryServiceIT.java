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
package org.ehrbase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.nedap.archie.rm.datavalues.DvText;
import com.nedap.archie.rm.directory.Folder;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.ehrbase.api.service.DirectoryService;
import org.ehrbase.api.service.EhrService;
import org.ehrbase.test.ServiceIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@ServiceIntegrationTest
class DirectoryServiceIT {

    @Autowired
    EhrService ehrService;

    @Autowired
    DirectoryService directoryService;

    @Test
    void findsCommitTimeOfEachVersion() {
        UUID ehrId = ehrService.create(null, null);
        Folder created = directoryService.create(ehrId, directory());

        OffsetDateTime creation = directoryService.findCommitTime(ehrId, 1).orElseThrow();
        assertThat(creation).isCloseTo(OffsetDateTime.now(), within(1, ChronoUnit.MINUTES));

        directoryService.update(ehrId, directory(), (ObjectVersionId) created.getUid());

        assertThat(directoryService.findCommitTime(ehrId, 1)).contains(creation);
        assertThat(directoryService.findCommitTime(ehrId, 2))
                .hasValueSatisfying(update -> assertThat(update).isAfter(creation));
        assertThat(directoryService.findCommitTime(ehrId, 3)).isEmpty();
    }

    private static Folder directory() {
        Folder folder = new Folder();
        folder.setArchetypeNodeId("openEHR-EHR-FOLDER.generic.v1");
        folder.setName(new DvText("root"));
        return folder;
    }
}
