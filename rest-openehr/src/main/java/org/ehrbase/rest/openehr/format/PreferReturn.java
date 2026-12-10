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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.apache.commons.lang3.EnumUtils;

/// The `return` preference of the HTTP `Prefer` request header (RFC 7240), as used by the openEHR REST API
/// 1.1.0 for `POST` and `PUT` operations.
///
/// - [#MINIMAL] - no body, only headers (`Location`, `ETag`, ...). This is the default.
/// - [#IDENTIFIER] - a body holding only the identifier of the affected resource: `{"uid": "..."}`.
/// - [#REPRESENTATION] - a body holding the full representation of the affected resource.
public enum PreferReturn {
    MINIMAL,
    IDENTIFIER,
    REPRESENTATION;

    private static final String RETURN = "return";

    private final String headerValue = RETURN + "=" + name().toLowerCase(Locale.ROOT);

    /// @return the header form of the preference, e.g. `return=identifier`, as used for `Preference-Applied`
    public String headerValue() {
        return headerValue;
    }

    /// @return whether a response to this preference has a body; only [#MINIMAL] has none
    public boolean hasBody() {
        return this != MINIMAL;
    }

    /// Resolves the `return` preference of a `Prefer` header. Absent headers, headers without a `return`
    /// preference and unknown `return` values all resolve to [#MINIMAL], the default of the openEHR REST API.
    ///
    /// @param preferHeader raw `Prefer` header value, may be `null`
    /// @return the requested preference, or [#MINIMAL]
    public static PreferReturn of(String preferHeader) {
        return find(preferHeader).orElse(MINIMAL);
    }

    /// Finds a supported `return` preference in a `Prefer` header.
    ///
    /// The header may hold several comma separated preferences (several `Prefer` headers are joined with
    /// commas, too), each optionally followed by `;` parameters, e.g. `return=representation, resolve_refs`.
    /// Preference names and values are compared case-insensitively and values may be quoted. As required by
    /// RFC 7240 section 2, only the first `return` preference counts: if its value is not supported, later
    /// `return` preferences are ignored and the result is empty.
    ///
    /// @param preferHeader raw `Prefer` header value, may be `null`
    /// @return the requested preference, or empty if the header holds no supported `return` preference
    public static Optional<PreferReturn> find(String preferHeader) {
        if (preferHeader == null || preferHeader.isBlank()) {
            return Optional.empty();
        }
        for (String preference : splitUnquoted(preferHeader, ',')) {
            String value = returnValue(preference);
            if (value != null) {
                return fromValue(value);
            }
        }
        return Optional.empty();
    }

    /// @return the unquoted value of a `return` preference (empty if it has none), or `null` for any other
    /// preference
    private static String returnValue(String preference) {
        String token = splitUnquoted(preference, ';').getFirst();

        int eqIdx = token.indexOf('=');
        String name = eqIdx < 0 ? token : token.substring(0, eqIdx);
        if (!RETURN.equalsIgnoreCase(name.trim())) {
            return null;
        }
        return eqIdx < 0 ? "" : unquote(token.substring(eqIdx + 1).trim());
    }

    /// Splits at every `separator` outside of a double quoted string, so that quoted values may contain `,`
    /// and `;`.
    private static List<String> splitUnquoted(String value, char separator) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c == '"') {
                i = closingQuote(value, i);
            } else if (c == separator) {
                parts.add(value.substring(start, i));
                start = i + 1;
            }
            i++;
        }
        parts.add(value.substring(start));
        return parts;
    }

    /// @return the index of the quote closing the quoted string opened at `openingQuote`, or an index at or past
    /// the end of `value` if it is not closed; a backslash escapes the next character (RFC 7230 quoted-pair)
    private static int closingQuote(String value, int openingQuote) {
        int i = openingQuote + 1;
        while (i < value.length() && value.charAt(i) != '"') {
            i += value.charAt(i) == '\\' ? 2 : 1;
        }
        return i;
    }

    private static Optional<PreferReturn> fromValue(String value) {
        return Optional.ofNullable(EnumUtils.getEnumIgnoreCase(PreferReturn.class, value));
    }

    /// @return the content of a quoted string with its quoted-pairs (RFC 7230) resolved, or `value` unchanged if
    /// it is not a single, closed quoted string
    private static String unquote(String value) {
        if (value.isEmpty() || value.charAt(0) != '"') {
            return value;
        }
        StringBuilder content = new StringBuilder(value.length());
        int i = 1;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c == '"') {
                return i == value.length() - 1 ? content.toString() : value;
            }
            if (c == '\\' && i + 1 < value.length()) {
                i++;
                c = value.charAt(i);
            }
            content.append(c);
            i++;
        }
        return value;
    }
}
