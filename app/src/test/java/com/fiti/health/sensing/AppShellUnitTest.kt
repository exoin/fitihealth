package com.fiti.health.sensing

import org.junit.Assert.assertEquals
import org.junit.Test

class AppShellUnitTest {
    @Test
    fun m0ScreenConstantsMatchSpecification() {
        assertEquals("FiTi Health M0", M0_SCREEN_TEXT)
        assertEquals(0xFF000000L, M0_BACKGROUND_HEX)
        assertEquals(0xFFF5F5F7L, M0_TEXT_HEX)
    }
}
