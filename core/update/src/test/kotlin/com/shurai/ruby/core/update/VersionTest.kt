// Unit tests for Version parsing and semantic comparison (v prefix, numeric prereleases, stable > prerelease).
// Version ayrıştırma ve sürüm karşılaştırması birim testleri (v öneki, sayısal ön sürümler, kararlı > ön sürüm).
package com.shurai.ruby.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun parsesStableAndVPrefixedTags() {
        val plain = Version.parse("0.1.0")
        val lowerV = Version.parse("v0.1.0")
        val upperV = Version.parse("V0.1.0")

        assertNotNull(plain)
        assertEquals(Version(0, 1, 0), plain)
        assertEquals(plain, lowerV)
        assertEquals(plain, upperV)
        assertFalse(plain!!.isPrerelease)
        assertEquals("0.1.0", plain.toString())
    }

    @Test
    fun parsesPrereleaseTags() {
        val beta = Version.parse("v0.1.0-beta.3")
        assertNotNull(beta)
        assertTrue(beta!!.isPrerelease)
        assertEquals(Version(0, 1, 0, Version.PreRelease("beta", 3)), beta)
        assertEquals("0.1.0-beta.3", beta.toString())

        val upperBeta = Version.parse("V0.1.0-Beta.3")
        assertEquals(beta, upperBeta)
    }

    @Test
    fun rejectsUnparseableTags() {
        val invalid = listOf(
            "",
            "v",
            "nightly",
            "release-1",
            "0.1.0-",
            "0.1.0-beta.",
            "0.1.0-beta.abc",
            "1.2.3.4",
            "0.1.0-123",
        )
        invalid.forEach { tag ->
            assertNull("Expected null for '$tag'", Version.parse(tag))
        }
    }

    @Test
    fun stableOutranksPrerelease() {
        val beta9 = requireNotNull(Version.parse("0.1.0-beta.9"))
        val rc1 = requireNotNull(Version.parse("0.1.0-rc.1"))
        val stable = requireNotNull(Version.parse("0.1.0"))

        assertTrue(stable > beta9)
        assertTrue(stable > rc1)
        assertTrue(beta9 < stable)
    }

    @Test
    fun prereleaseNumbersCompareNumerically() {
        val beta9 = requireNotNull(Version.parse("0.1.0-beta.9"))
        val beta10 = requireNotNull(Version.parse("0.1.0-beta.10"))

        assertTrue(beta10 > beta9)
        assertTrue(beta9 < beta10)
    }

    @Test
    fun prereleaseNamesCompareAlphabeticallyBeforeNumber() {
        val alpha10 = requireNotNull(Version.parse("0.1.0-alpha.10"))
        val betaUnnumbered = requireNotNull(Version.parse("0.1.0-beta"))
        val beta1 = requireNotNull(Version.parse("0.1.0-beta.1"))
        val rc1 = requireNotNull(Version.parse("0.1.0-rc.1"))

        assertTrue(alpha10 < betaUnnumbered)
        assertTrue(betaUnnumbered < beta1)
        assertTrue(beta1 < rc1)
    }

    @Test
    fun sortsMixedVersionsInExpectedOrder() {
        val expected = listOf(
            "0.0.9",
            "0.1.0-alpha.1",
            "0.1.0-beta",
            "0.1.0-beta.2",
            "0.1.0-beta.9",
            "0.1.0-beta.10",
            "0.1.0-rc.1",
            "0.1.0",
            "0.2.0-beta.1",
            "0.2.0",
            "1.0.0",
        )
        val input = listOf(
            "v1.0.0",
            "0.1.0-beta.10",
            "v0.1.0",
            "0.0.9",
            "0.1.0-beta.2",
            "v0.2.0-beta.1",
            "0.1.0-alpha.1",
            "0.1.0-beta.9",
            "0.1.0-rc.1",
            "0.2.0",
            "0.1.0-beta",
        )

        val sorted = input.mapNotNull(Version::parse).sorted().map(Version::toString)
        assertEquals(expected, sorted)
    }
}
