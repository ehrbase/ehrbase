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
package org.ehrbase.rest.openehr.specification;

/// OpenAPI texts for the `Prefer` handling (openEHR REST API 1.1.0) shared by the create and update operations.
final class PreferDocumentation {

    static final String PREFERENCE_APPLIED_ANY =
            "The applied <code>return</code> preference: <code>return=minimal</code>, <code>return=identifier</code> or <code>return=representation</code>. Only sent when the request's <code>Prefer</code> header holds a supported <code>return</code> value.";

    static final String PREFERENCE_APPLIED_BODY =
            "The applied <code>return</code> preference: <code>return=identifier</code> or <code>return=representation</code>.";

    static final String PREFERENCE_APPLIED_MINIMAL =
            "<code>return=minimal</code>, only sent when the request's <code>Prefer</code> header asks for it.";

    static final String NO_CONTENT_MINIMAL =
            "No Content, is returned when the <code>Prefer</code> header is missing, holds no supported <code>return</code> value or is set to <code>return=minimal</code>.";

    private PreferDocumentation() {}
}
