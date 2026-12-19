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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GenericVersionTest extends AbstractVersionTest {

    @ParameterizedTest
    @CsvSource(
            value = {
                "1, IS_EQUAL_TO, 1.0",
                "1, IS_EQUAL_TO, 1.00",
                "1.0.0, IS_EQUAL_TO, 1.0.0.0",
                "1.0.0, IS_EQUAL_TO, 1.0.0.0.0",
                "1.01, IS_EQUAL_TO, 1.1",
                "1.0-RC1, IS_EQUAL_TO, 1.0.rc1",
                "1.0, IS_LOWER_THAN, 1.0.1",
                "1.0.0.0.1, IS_HIGHER_THAN, 1.0.0",
            })
    void testCompareTo(String versionA, ComparisonExpectation expectation, String versionB) {
        expectation.evaluate(new GenericVersion("generic", versionA), new GenericVersion("generic", versionB));
    }
}
