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

import static io.github.nscuro.versatile.version.KnownVersioningSchemes.SCHEME_RPM;
import static io.github.nscuro.versatile.version.VersionUtils.isAsciiNumeric;
import static io.github.nscuro.versatile.version.VersionUtils.stripLeadingZeros;
import static java.util.Objects.requireNonNull;

import io.github.nscuro.versatile.spi.InvalidVersionException;
import io.github.nscuro.versatile.spi.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * A {@link Version} implementation for the {@code rpm} versioning scheme.
 *
 * @see <a href="https://rpm-software-management.github.io/rpm/manual/dependencies.html">RPM versioning docs</a>
 * @see <a href="https://github.com/rpm-software-management/rpm/blob/rpm-4.19.0-rc1/rpmio/rpmvercmp.c">RPM version comparison logic</a>
 * @see <a href="https://github.com/rpm-software-management/rpm/blob/rpm-6.1.0-release/rpmio/rpmver.cc#L115-L127">RPM epoch, version and release comparison logic</a>
 */
public class RpmVersion extends Version {

    /**
     * @since 0.8.0
     */
    public static class Provider extends AbstractBuiltinVersionProvider {

        public Provider() {
            super(Set.of(SCHEME_RPM), (scheme, versionStr) -> new RpmVersion(versionStr));
        }
    }

    private static final Pattern VERSION_PATTERN = Pattern.compile("""
            ^((?<epoch>\\d+):)?(?<version>[^-]+?)(-(?<release>[^-]+))?$\
            """);
    private static final Pattern VERSION_SEGMENT_PATTERN = Pattern.compile("[a-zA-Z]+|[0-9]+|~|\\^");

    private final long epoch;
    private final String version;
    private final @Nullable String release;
    private final String[] versionSegments;
    private final String[] releaseSegments;

    /**
     * Create a new {@link RpmVersion}.
     *
     * @param versionStr The raw RPM version
     * @throws InvalidVersionException When the provided {@code versionStr} is not a valid RPM version
     */
    RpmVersion(final String versionStr) {
        super(SCHEME_RPM, versionStr);

        final Matcher versionMatcher = VERSION_PATTERN.matcher(versionStr);
        if (!versionMatcher.find()) {
            throw new InvalidVersionException(versionStr, """
                    Provided version "%s" does not match the RPM version format \
                    [epoch:]version[-release]\
                    """.formatted(versionStr));
        }

        // https://github.com/rpm-software-management/rpm/blob/rpm-6.1.0-release/build/parsePreamble.cc#L935-L946
        try {
            this.epoch = Optional.ofNullable(versionMatcher.group("epoch"))
                    .map(Integer::parseUnsignedInt)
                    .map(Integer::toUnsignedLong)
                    .orElse(0L);
        } catch (NumberFormatException e) {
            throw new InvalidVersionException(versionStr, "Epoch is too large", e);
        }

        this.version = requireNonNull(versionMatcher.group("version"), "version must not be null");
        this.release = versionMatcher.group("release");

        this.versionSegments = splitSegments(this.version);
        this.releaseSegments = this.release != null ? splitSegments(this.release) : new String[0];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isStable() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int compareTo(final Version other) {
        if (other instanceof final RpmVersion otherVersion) {
            if (this.epoch == otherVersion.epoch
                    && Objects.equals(this.version, otherVersion.version)
                    && Objects.equals(this.release, otherVersion.release)) {
                return 0;
            }

            int comparisonResult = Long.compare(this.epoch, otherVersion.epoch);
            if (comparisonResult != 0) {
                return comparisonResult;
            }

            comparisonResult = !this.version.equals(otherVersion.version)
                    ? rpmVerCmp(this.versionSegments, otherVersion.versionSegments)
                    : 0;
            if (comparisonResult != 0) {
                return comparisonResult;
            }

            if (this.release == null || otherVersion.release == null) {
                return Boolean.compare(this.release != null, otherVersion.release != null);
            }

            return !this.release.equals(otherVersion.release)
                    ? rpmVerCmp(this.releaseSegments, otherVersion.releaseSegments)
                    : 0;
        }

        throw new IllegalArgumentException("%s can only be compared with its own type, but got %s"
                .formatted(this.getClass().getName(), other.getClass().getName()));
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                scheme,
                epoch,
                comparableSegments(versionSegments),
                release != null ? comparableSegments(releaseSegments) : null);
    }

    public long epoch() {
        return epoch;
    }

    public String version() {
        return version;
    }

    public @Nullable String release() {
        return release;
    }

    private static String[] splitSegments(String value) {
        final var segments = new ArrayList<String>();
        final Matcher matcher = VERSION_SEGMENT_PATTERN.matcher(value);
        while (matcher.find()) {
            segments.add(requireNonNull(matcher.group(), "segment must not be null"));
        }

        return segments.toArray(new String[0]);
    }

    // Comparison ignores leading zeros of numeric segments.
    private static List<String> comparableSegments(String[] segments) {
        final var result = new ArrayList<String>(segments.length);
        for (final String segment : segments) {
            result.add(isAsciiNumeric(segment) ? stripLeadingZeros(segment) : segment);
        }

        return result;
    }

    private static int rpmVerCmp(String[] segmentsA, String[] segmentsB) {
        // Loop through each version segment of a and b, and compare them.
        for (int i = 0; i < Math.max(segmentsA.length, segmentsB.length); i++) {
            String segmentA = i < segmentsA.length ? segmentsA[i] : "";
            String segmentB = i < segmentsB.length ? segmentsB[i] : "";

            // Handle the tilde separator, it sorts before everything else.
            if (segmentA.equals("~") || segmentB.equals("~")) {
                if (!segmentA.equals("~")) {
                    return 1;
                }
                if (!segmentB.equals("~")) {
                    return -1;
                }
                continue;
            }

            // Handle caret separator. Concept is the same as tilde,
            // except that if one of the strings ends (base version),
            // the other is considered as higher version.
            if (segmentA.startsWith("^") || segmentB.startsWith("^")) {
                if (segmentA.isEmpty()) {
                    return -1;
                }
                if (segmentB.isEmpty()) {
                    return 1;
                }
                if (!segmentA.equals("^")) {
                    return 1;
                }
                if (!segmentB.equals("^")) {
                    return -1;
                }
                continue;
            }

            // If we ran to the end of either, we are finished with the loop.
            if (segmentA.isEmpty() || segmentB.isEmpty()) {
                break;
            }

            if (isAsciiNumeric(segmentA)) {
                // Numeric segments are always newer than alpha segments.
                if (!isAsciiNumeric(segmentB)) {
                    return 1;
                }

                // Compare numerically, ignoring any leading zeroes.
                final int numComparisonResult = compareNumericSegments(segmentA, segmentB);
                if (numComparisonResult != 0) {
                    return numComparisonResult;
                }
            } else if (isAsciiNumeric(segmentB)) {
                return -1;
            } else {
                // Compare both segments as strings. Don't return if they are equal
                // because there might be more segments to compare.
                final int strComparisonResult = segmentA.compareTo(segmentB);
                if (strComparisonResult != 0) {
                    return strComparisonResult;
                }
            }
        }

        // This catches the case where all numeric and alpha segments have
        // compared identically but the segment separating characters were
        // different.
        return Integer.compare(segmentsA.length, segmentsB.length);
    }

    private static int compareNumericSegments(final String a, final String b) {
        // Indices of the first non-zero digit (i.e. position after leading zeroes).
        final int startA = leadingZeroEnd(a);
        final int startB = leadingZeroEnd(b);
        final int lenA = a.length() - startA;
        final int lenB = b.length() - startB;

        // Whichever number has more significant digits wins.
        if (lenA != lenB) {
            return lenA > lenB ? 1 : -1;
        }

        for (int i = 0; i < lenA; i++) {
            final char ca = a.charAt(startA + i);
            final char cb = b.charAt(startB + i);
            if (ca != cb) {
                return ca < cb ? -1 : 1;
            }
        }

        return 0;
    }

    private static int leadingZeroEnd(String segment) {
        int i = 0;
        while (i < segment.length() && segment.charAt(i) == '0') {
            i++;
        }

        return i;
    }
}
