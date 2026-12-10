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
package org.ehrbase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.nedap.archie.rm.archetyped.Archetyped;
import com.nedap.archie.rm.changecontrol.OriginalVersion;
import com.nedap.archie.rm.datavalues.DvText;
import com.nedap.archie.rm.datavalues.quantity.datetime.DvDateTime;
import com.nedap.archie.rm.ehr.Ehr;
import com.nedap.archie.rm.ehr.EhrStatus;
import com.nedap.archie.rm.generic.PartySelf;
import com.nedap.archie.rm.support.identification.ArchetypeID;
import com.nedap.archie.rm.support.identification.HierObjectId;
import com.nedap.archie.rm.support.identification.ObjectVersionId;
import com.nedap.archie.rm.support.identification.PartyRef;
import com.nedap.archie.rm.support.identification.UIDBasedId;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.ehrbase.api.exception.DuplicateSubjectException;
import org.ehrbase.api.exception.ObjectNotFoundException;
import org.ehrbase.api.service.EhrService;
import org.ehrbase.api.service.SystemService;
import org.ehrbase.api.service.ValidationService;
import org.ehrbase.openehr.sdk.util.rmconstants.RmConstants;
import org.ehrbase.repository.CompositionRepository;
import org.ehrbase.repository.EhrFolderRepository;
import org.ehrbase.repository.EhrRepository;
import org.ehrbase.repository.experimental.ItemTagRepository;
import org.ehrbase.test.assertions.EhrStatusAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.dao.DuplicateKeyException;

class EhrServiceTest {

    private final SystemService systemService = () -> "test-ehr-service";

    private final ValidationService validationService = mock("Mock Validation Service");
    private final EhrFolderRepository ehrFolderRepository = mock("Mock Repository");
    private final CompositionRepository compositionRepository = mock("Mock Composition Repository");

    private final EhrRepository ehrRepository = mock("Mock Ehr Repository");
    private final ItemTagRepository itemTagRepository = mock("Mock Item Tag Repository");

    private final EhrService spyEhrService = spy(new EhrServiceImp(
            validationService,
            systemService,
            ehrFolderRepository,
            compositionRepository,
            ehrRepository,
            itemTagRepository));

    @BeforeEach
    void setUp() {
        Mockito.reset(validationService, ehrFolderRepository, compositionRepository, ehrRepository);
    }

    private EhrService service() {

        return spyEhrService;
    }

    private static EhrStatus ehrStatus() {
        return ehrStatus(null, null);
    }

    private static EhrStatus ehrStatus(UIDBasedId id, PartySelf subject) {
        return new EhrStatus(
                id,
                "openEHR-EHR-EHR_STATUS.generic.v1",
                new DvText("EHR Status"),
                new Archetyped(new ArchetypeID("openEHR-EHR-EHR_STATUS.generic.v1"), RmConstants.RM_VERSION_1_0_4),
                null,
                null,
                null,
                null,
                subject,
                true,
                true,
                null);
    }

    private static <T> OriginalVersion<T> originalVersion(Object id, T data) {
        return new OriginalVersion<T>(
                new ObjectVersionId(id.toString()), null, data, null, null, null, null, null, null);
    }

    @Test
    void createDefaults() {

        UUID ehrId = UUID.fromString("64aa777e-942c-45c0-97c9-835a5371025a");

        CreationResult result = runCreateEhr(service(), ehrId, null);

        verify(validationService, never()).check(any(EhrStatus.class));

        assertThat(result.ehrId).isEqualTo(ehrId);
        EhrStatusAssert.assertThat(result.ehrStatus)
                .hasIdRoot()
                .hasIdExtension("test-ehr-service::1")
                .isEqualToIgnoreId(ehrStatus(null, new PartySelf()));
    }

    @Test
    void createWithEhrStatus() {

        UUID ehrId = UUID.fromString("ac7979e1-c84b-4a3a-affb-716d8651c37d");
        EhrStatus ehrStatusDto = ehrStatus(
                new HierObjectId("49995d4b-2cff-445c-ae38-579919007a72"),
                new PartySelf(new PartyRef(new HierObjectId("42"), "some:external_id", "my_type")));
        CreationResult result = runCreateEhr(service(), ehrId, ehrStatusDto);

        verify(validationService, times(1)).check(any(EhrStatus.class));

        assertThat(result.ehrId).isEqualTo(ehrId);
        EhrStatusAssert.assertThat(result.ehrStatus)
                .hasIdRoot()
                .hasIdExtension("test-ehr-service::1")
                .isEqualToIgnoreId(ehrStatusDto);
    }

    @Test
    void createWithEhrStatusIdReplaced() {

        UUID ehrId = UUID.fromString("64aa777e-942c-45c0-97c9-835a5371025a");
        EhrStatus ehrStatusDto = ehrStatus(new HierObjectId("invalid"), null);
        CreationResult result = runCreateEhr(service(), ehrId, ehrStatusDto);

        assertThat(UUID.fromString(result.ehrStatus.getUid().getRoot().getValue()))
                .isNotNull();
    }

    @Test
    void createWithEhrStatusErrorConflict() {

        UUID ehrId = UUID.fromString("35ac68ba-7147-455c-adbc-c31f1faa675b");
        EhrStatus ehrStatusDto = ehrStatus(new HierObjectId("invalid"), null);
        CreationResult result = runCreateEhr(service(), ehrId, ehrStatusDto);

        assertThat(UUID.fromString(result.ehrStatus.getUid().getRoot().getValue()))
                .isNotNull();
    }

    @Test
    void createWithEhrStatusErrorPartyExist() {

        UUID ehrId = UUID.fromString("73d7cf5c-03b3-4b57-b689-d7f6be579049");
        EhrStatus ehrStatusDto = ehrStatus(
                new HierObjectId("20b5cb7a-4431-4524-96ea-56f80bc00496"),
                new PartySelf(new PartyRef(new HierObjectId("42"), "some:namespace", "some_type")));

        doThrow(new DuplicateKeyException("\"ehr_status_subject_idx\""))
                .when(ehrRepository)
                .commit(
                        ArgumentMatchers.eq(ehrId),
                        ArgumentMatchers.any(),
                        ArgumentMatchers.any(),
                        ArgumentMatchers.any());

        assertThatThrownBy(() -> runCreateEhr(service(), ehrId, ehrStatusDto))
                .isInstanceOf(DuplicateSubjectException.class)
                .hasMessage("Supplied subject is already used by a different EHR in the same namespace.")
                .hasMessageNotContaining("42")
                .hasMessageNotContaining("some:namespace")
                .extracting("subjectId", "subjectNamespace")
                .containsExactly("42", "some:namespace");
    }

    private record CreationResult(UUID ehrId, EhrStatus ehrStatus) {}

    private CreationResult runCreateEhr(EhrService service, UUID ehrId, EhrStatus ehrStatusDto) {

        ArgumentCaptor<EhrStatus> captor = ArgumentCaptor.forClass(EhrStatus.class);
        UUID createdEhrId = service.create(ehrId, ehrStatusDto);

        verify(ehrRepository, times(1)).commit(eq(createdEhrId), captor.capture(), isNull(), isNull());
        return new CreationResult(
                createdEhrId, captor.getAllValues().stream().findFirst().orElseThrow());
    }

    @Test
    void getEhrStatusErrorEhrNotFound() {

        UUID ehrId = UUID.fromString("ce3a8b60-cfba-4081-8583-8113d12a6118");

        EhrService service = service();
        doReturn(true).when(ehrRepository).hasEhr(ehrId);

        assertThatThrownBy(() -> service.getEhrStatus(ehrId))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("EHR with id ce3a8b60-cfba-4081-8583-8113d12a6118 not found");
    }

    @Test
    void getEhrStatusErrorHeadNotFound() {

        UUID ehrId = UUID.fromString("ce3a8b60-cfba-4081-8583-8113d12a6118");

        EhrService service = service();
        doReturn(false).when(ehrRepository).hasEhr(ehrId);
        doReturn(Optional.empty()).when(ehrRepository).findHead(ehrId);

        assertThatThrownBy(() -> service.getEhrStatus(ehrId))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("EHR with id ce3a8b60-cfba-4081-8583-8113d12a6118 not found");
    }

    @Test
    void getEhrStatus() {

        UUID ehrId = UUID.fromString("ce3a8b60-cfba-4081-8583-8113d12a6118");
        EhrStatus ehrStatusDto = ehrStatus();

        EhrService service = service();
        doReturn(true).when(ehrRepository).hasEhr(ehrId);
        doReturn(Optional.of(ehrStatusDto)).when(ehrRepository).findHead(ehrId);

        EhrStatus ehrStatus = service.getEhrStatus(ehrId);
        assertThat(ehrStatus).isEqualTo(ehrStatusDto);
    }

    @Test
    void getEhr() {

        UUID ehrId = UUID.fromString("ce3a8b60-cfba-4081-8583-8113d12a6118");
        ObjectVersionId statusId = new ObjectVersionId("0ce5e8c6-2fd1-4b5a-a5f7-14e9b4b1e3a0::test-ehr-service::1");
        OffsetDateTime created = OffsetDateTime.parse("2026-12-08T10:15:30+01:00");

        EhrService service = service();
        doReturn(ehrStatus(statusId, null)).when(service).getEhrStatus(ehrId);
        doReturn(created).when(ehrRepository).findEhrCreationTime(ehrId);

        Ehr ehr = service.getEhr(ehrId);

        assertThat(ehr.getSystemId().getValue()).isEqualTo("test-ehr-service");
        assertThat(ehr.getEhrId().getValue()).isEqualTo(ehrId.toString());
        assertThat(ehr.getTimeCreated()).isEqualTo(new DvDateTime(created));
        assertThat(ehr.getEhrStatus().getId()).isSameAs(statusId);
        assertThat(ehr.getEhrStatus().getNamespace()).isEqualTo("local");
        assertThat(ehr.getEhrStatus().getType()).isEqualTo(RmConstants.EHR_STATUS);
        assertThat(ehr.getEhrAccess()).isNull();
    }

    @Test
    void getEhrNotFound() {

        UUID ehrId = UUID.fromString("ce3a8b60-cfba-4081-8583-8113d12a6118");
        EhrService service = service();
        doReturn(false).when(ehrRepository).hasEhr(ehrId);
        doReturn(Optional.empty()).when(ehrRepository).findHead(ehrId);

        assertThatThrownBy(() -> service.getEhr(ehrId)).isInstanceOf(ObjectNotFoundException.class);
    }

    @Test
    void getEhrStatusAtVersionEhrNotFound() {

        UUID ehrId = UUID.fromString("d783d2f0-0686-4dc0-a04e-0c7272687952");
        UUID statusId = UUID.fromString("b08d2dca-f79b-480a-a2fa-f1b1dd997667");

        EhrService service = service();
        doReturn(false).when(ehrRepository).hasEhr(ehrId);

        assertThatThrownBy(() -> service.getEhrStatusAtVersion(ehrId, statusId, 2))
                .isInstanceOf(ObjectNotFoundException.class)
                .hasMessage("EHR with id d783d2f0-0686-4dc0-a04e-0c7272687952 not found");
    }

    @Test
    void getEhrStatusAtVersionNotFound() {

        UUID ehrId = UUID.fromString("d783d2f0-0686-4dc0-a04e-0c7272687952");
        UUID statusId = UUID.fromString("1990b6e5-7d26-4bc6-9f54-0cf7f0b65855");

        EhrService service = service();
        doReturn(true).when(ehrRepository).hasEhr(ehrId);

        assertThat(service.getEhrStatusAtVersion(ehrId, statusId, 3)).isEmpty();
    }

    @Test
    void getEhrStatusAtVersion() {

        UUID ehrId = UUID.fromString("d783d2f0-0686-4dc0-a04e-0c7272687952");
        UUID statusId = UUID.fromString("d4bab064-23a9-44e5-a7a2-5e62ff00b651");
        EhrStatus ehrStatusDto = ehrStatus();
        OriginalVersion<EhrStatus> expectedVersion = originalVersion(statusId, ehrStatusDto);
        EhrService service = service();

        doReturn(true).when(ehrRepository).hasEhr(ehrId);
        doReturn(Optional.of(expectedVersion)).when(ehrRepository).getOriginalVersionStatus(ehrId, statusId, 5);

        OriginalVersion<EhrStatus> originalVersion =
                service.getEhrStatusAtVersion(ehrId, statusId, 5).orElseThrow();
        assertThat(originalVersion.getUid()).isEqualTo(expectedVersion.getUid());
        assertThat(originalVersion.getData()).isEqualTo(ehrStatusDto);
    }

    @Test
    void updateStatusErrorEhrNotFound() {

        UUID ehrId = UUID.fromString("ccf560ea-06dd-4c0b-815f-89b076de674a");
        ObjectVersionId ifMatch = new ObjectVersionId("10a0ec8e-c459-4a28-bad4-fbdc03593ac1", "some-system", "7");
        EhrStatus ehrStatusDto = ehrStatus(ifMatch, null);
        EhrService service = service();

        doThrow(new ObjectNotFoundException("EHR", "Test"))
                .when(ehrRepository)
                .update(eq(ehrId), any(), isNull(), isNull());

        assertThatThrownBy(() -> service.updateStatus(ehrId, ehrStatusDto, ifMatch, null, null))
                .isInstanceOf(ObjectNotFoundException.class);
    }

    @Test
    void updateStatus() {

        UUID ehrId = UUID.fromString("ccf560ea-06dd-4c0b-815f-89b076de674a");
        ObjectVersionId ifMatch = new ObjectVersionId("10a0ec8e-c459-4a28-bad4-fbdc03593ac1", "some-system", "7");
        EhrStatus ehrStatusDto = ehrStatus(ifMatch, null);
        EhrService service = service();

        doReturn(Optional.of(ehrStatusDto)).when(ehrRepository).findHead(ehrId);

        EhrStatus ehrResult = service.updateStatus(ehrId, ehrStatusDto, ifMatch, null, null);
        ObjectVersionId versionId = (ObjectVersionId) ehrResult.getUid();

        verify(validationService, times(1)).check(ehrStatusDto);
        verify(ehrRepository, times(1)).update(eq(ehrId), any(), isNull(), isNull());

        assertThat(versionId.getObjectId()).isEqualTo(ifMatch.getObjectId());
        assertThat(versionId.getVersionTreeId().getValue()).isEqualTo("8");
    }
}
