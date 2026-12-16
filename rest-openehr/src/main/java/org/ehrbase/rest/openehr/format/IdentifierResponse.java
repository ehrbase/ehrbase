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

import com.fasterxml.jackson.annotation.JsonRootName;

/// Response body for `Prefer: return=identifier` (openEHR REST API 1.1.0): a single object with a single
/// `uid` attribute holding the identifier of the affected resource, e.g.
/// `{"uid": "8849182c-82ad-4088-a07f-48ead4180515::openEHRSys.example.com::3"}`.
///
/// For versioned resources (EHR_STATUS, COMPOSITION, FOLDER) the `uid` is the version uid of the created or
/// updated version, for an EHR it is the `ehr_id` and for a CONTRIBUTION the contribution uid.
///
/// @param uid identifier of the affected resource
@JsonRootName("identifier")
public record IdentifierResponse(String uid) {}
