/*
 * This file is part of versatile.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) Niklas Düster. All Rights Reserved.
 */
package io.github.nscuro.versatile.version;

import org.jspecify.annotations.Nullable;

/**
 * @since 0.9.0
 */
final class VersionUtils {

    private VersionUtils() {}

    static boolean isAsciiDigit(char c) {
        return c >= '0' && c <= '9';
    }

    static boolean isAsciiAlphaNumeric(char c) {
        return isAsciiDigit(c) || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '-';
    }

    static boolean isAsciiAlphaNumeric(@Nullable String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }

        for (int i = 0; i < str.length(); i++) {
            if (!isAsciiAlphaNumeric(str.charAt(i))) {
                return false;
            }
        }

        return true;
    }

    static boolean isAsciiNumeric(@Nullable String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }

        for (int i = 0; i < str.length(); i++) {
            if (!isAsciiDigit(str.charAt(i))) {
                return false;
            }
        }

        return true;
    }

    static String stripLeadingZeros(String digits) {
        int start = 0;
        while (start < digits.length() && digits.charAt(start) == '0') {
            start++;
        }

        return digits.substring(start);
    }

    // Compares digit strings without parsing them, because most schemes set no upper bound on their length.
    static int compareNumeric(String a, String b) {
        final String strippedA = stripLeadingZeros(a);
        final String strippedB = stripLeadingZeros(b);

        final int comparisonResult = Integer.compare(strippedA.length(), strippedB.length());
        if (comparisonResult != 0) {
            return comparisonResult;
        }

        return Integer.signum(strippedA.compareTo(strippedB));
    }

    // Folds like String#compareToIgnoreCase. String#toLowerCase differs, e.g. for 'ı'.
    static String foldCase(String str) {
        final var sb = new StringBuilder(str.length());
        str.codePoints()
                .map(codePoint -> Character.toLowerCase(Character.toUpperCase(codePoint)))
                .forEach(sb::appendCodePoint);

        return sb.toString();
    }
}
