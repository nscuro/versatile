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

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.nscuro.versatile.spi.InvalidVersionException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DebianVersionTest extends AbstractVersionTest {

    @ParameterizedTest
    @CsvSource(
            value = {
                "0, IS_LOWER_THAN, 1",
                "1, IS_EQUAL_TO, 1",
                "114.0.5735.106-1~deb11u1, IS_LOWER_THAN, 114.0.5735.133-1~deb12u1",
                "114.0.5735.133-1, IS_HIGHER_THAN, 114.0.5735.133-1~deb12u1",
                "6.2.0-3+deb12u4A~5.2.0.202611021823, IS_EQUAL_TO, 6.2.0-3+deb12u4A~5.2.0.202611021823",
                "6.2.0-3+deb12u4A~5.2.0.202611021823, IS_LOWER_THAN, 6.2.0-3+deb12u4A~5.2.0.202611021824",
                "6.2.0-3+deb12u4A~5.2.0.202611021823, IS_HIGHER_THAN, 6.2.0-3+deb12u4",
                "1.9999999999, IS_LOWER_THAN, 1.10000000000",
                "1.0000000000010, IS_EQUAL_TO, 1.10",
                "1.0, IS_EQUAL_TO, 1.0-0",
                "1.0, IS_EQUAL_TO, 0:1.0",
                "1a, IS_EQUAL_TO, 1a0",
                "1a, IS_LOWER_THAN, 1a1"
            })
    void testCompareTo(final String versionA, final ComparisonExpectation expectation, final String versionB) {
        expectation.evaluate(new DebianVersion(versionA), new DebianVersion(versionB));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.0/foo", "1.0,2.0", "9999999999:1.0"})
    void testParseInvalid(final String versionStr) {
        assertThatThrownBy(() -> new DebianVersion(versionStr)).isInstanceOf(InvalidVersionException.class);
    }
}
