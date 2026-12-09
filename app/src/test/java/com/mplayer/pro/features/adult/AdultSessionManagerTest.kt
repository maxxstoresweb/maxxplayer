package com.mplayer.pro.features.adult

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdultSessionManagerTest {

    @Test
    fun testInitialStateIsLocked() {
        AdultSessionManager.lock()
        assertFalse(AdultSessionManager.isUnlocked.value)
    }

    @Test
    fun testLockFunctionality() {
        AdultSessionManager.setUnlockedForTesting(true)
        assertTrue(AdultSessionManager.isUnlocked.value)
        AdultSessionManager.lock()
        assertFalse(AdultSessionManager.isUnlocked.value)
    }

    @Test
    fun testPinValidationLength() {
        AdultSessionManager.lock()
        assertFalse("PIN menor que 4 digitos deve ser rejeitado", AdultSessionManager.verifyPin("12"))
        assertFalse("PIN maior que 4 digitos deve ser rejeitado", AdultSessionManager.verifyPin("12345"))
        assertFalse("PIN vazio deve ser rejeitado", AdultSessionManager.verifyPin(""))
    }
}
