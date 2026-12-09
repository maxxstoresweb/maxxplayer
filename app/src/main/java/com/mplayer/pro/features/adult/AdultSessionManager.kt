package com.mplayer.pro.features.adult

import com.mplayer.pro.core.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gerenciador singleton da sessao do modulo Adultos / HOT.
 * Mantem o estado de desbloqueio estritamente em memoria durante o ciclo de vida do app,
 * garantindo paridade com a sessionStorage do MAXX Web e prevenindo vazamentos de seguranca.
 */
object AdultSessionManager {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    /**
     * Valida o PIN inserido pelo usuario contra a senha oficial de controle parental.
     * Rejeita estritamente senhas mestras hardcoded (como 1110 ou 8888 do Web).
     */
    fun verifyPin(pin: String): Boolean {
        if (pin.length != 4) return false
        val expectedPin = SessionManager.getAdultPin()
        val success = pin == expectedPin
        if (success) {
            _isUnlocked.value = true
        }
        return success
    }

    /**
     * Bloqueia a sessao imediatamente ao sair da tela ou acionar "Bloquear Agora".
     */
    fun lock() {
        _isUnlocked.value = false
    }

    /**
     * Define estado de desbloqueio para integracao e testes controlados.
     */
    fun setUnlockedForTesting(unlocked: Boolean) {
        _isUnlocked.value = unlocked
    }
}
