package com.typelantern.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileNameTest {
    @Test
    fun namesAreTrimmedCollapsedAndCapped() {
        assertEquals("Mia", ProfileRepository.cleanName("  Mia  "))
        assertEquals("Mia Rose", ProfileRepository.cleanName("Mia \t  Rose"))
        assertEquals("", ProfileRepository.cleanName("   \n "))
        assertEquals("Ab", ProfileRepository.cleanName("A\u0007b"))
        val long = ProfileRepository.cleanName("Alexandria Catherine")
        assertEquals(ProfileRepository.MAX_NAME, "Alexandria Cat".length)
        assertEquals("Alexandria Cat", long)
        assertEquals("Alexandria", ProfileRepository.cleanName("Alexandria    Catherine".take(14))) // trailing space trimmed
    }
}
