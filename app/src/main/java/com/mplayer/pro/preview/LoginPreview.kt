package com.mplayer.pro.preview

import com.mplayer.pro.components.plans.*

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mplayer.pro.features.auth.LoginMethod
import com.mplayer.pro.features.auth.LoginScreenContent
import com.mplayer.pro.features.auth.LoginUiState
import com.mplayer.pro.components.MaxxLoadingDialog
import com.mplayer.pro.components.MaxxTestStartedDialog
import com.mplayer.pro.components.MaxxResaleCodeDialog
import com.mplayer.pro.features.auth.LoginErrorDialog
import com.mplayer.pro.components.plans.PlansAccountDialog
import com.mplayer.pro.features.auth.ServerConfigDialog

// ═══════════════════════════════════════════════════════════════════
// LOGIN PREVIEW CATALOG — Cobertura completa para paridade Web × Android
// Web tem 8 estados visuais; cada @Preview abaixo espelha um deles.
// Device spec: TV 1280×720 dpi 160 (compose/ui-tooling renderiza layout real)
// ═══════════════════════════════════════════════════════════════════

private const val TV_DEVICE = "spec:width=1280dp,height=720dp,dpi=160"

// ── 1. TELA INICIAL — seleção de método (3 cards) ──────────────────
@Preview(name = "01 Login · Seleção de Método", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_01_MethodSelect() {
    PreviewWrapper {
        LoginScreenContent(
            backgroundPosters = java.util.ArrayList<String>(),
            username = "", onUsernameChange = {},
            password = "", onPasswordChange = {},
            serverUrl = "http://exemplo.cc", onServerUrlChange = {},
            resaleCode = "", onResaleCodeChange = {},
            selectedMethod = null, onMethodChange = {},
            showServerDialog = false, onShowServerDialogChange = {},
            showResaleDialog = false, onShowResaleDialogChange = {},
            deviceMac = "00:11:22:33:44:55", deviceKey = "00112233",
            uiState = LoginUiState.Idle,
            loadingText = "Aguarde...",
            expirationWarning = null, testStartedWarning = null,
            onLoginSuccess = {}
        )
    }
}

// ── 2. FORMULÁRIO SENHA ────────────────────────────────────────────
@Preview(name = "02 Login · Senha Form", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_02_PasswordForm() {
    PreviewWrapper {
        LoginScreenContent(
            backgroundPosters = java.util.ArrayList<String>(),
            username = "admin", onUsernameChange = {},
            password = "password", onPasswordChange = {},
            serverUrl = "http://exemplo.cc", onServerUrlChange = {},
            resaleCode = "", onResaleCodeChange = {},
            selectedMethod = LoginMethod.PASSWORD, onMethodChange = {},
            showServerDialog = false, onShowServerDialogChange = {},
            showResaleDialog = false, onShowResaleDialogChange = {},
            deviceMac = "00:11:22:33:44:55", deviceKey = "00112233",
            uiState = LoginUiState.Idle,
            loadingText = "Aguarde...",
            expirationWarning = null, testStartedWarning = null,
            onLoginSuccess = {}
        )
    }
}

// ── 3. FORMULÁRIO CÓDIGO (revenda) ──────────────────────────────────
@Preview(name = "03 Login · Código Revenda Form", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_03_CodeForm() {
    PreviewWrapper {
        LoginScreenContent(
            backgroundPosters = java.util.ArrayList<String>(),
            username = "admin", onUsernameChange = {},
            password = "password", onPasswordChange = {},
            serverUrl = "http://exemplo.cc", onServerUrlChange = {},
            resaleCode = "885522", onResaleCodeChange = {},
            selectedMethod = LoginMethod.CODE, onMethodChange = {},
            showServerDialog = false, onShowServerDialogChange = {},
            showResaleDialog = false, onShowResaleDialogChange = {},
            deviceMac = "00:11:22:33:44:55", deviceKey = "00112233",
            uiState = LoginUiState.Idle,
            loadingText = "Aguarde...",
            expirationWarning = null, testStartedWarning = null,
            onLoginSuccess = {}
        )
    }
}

// ── 4. FORMULÁRIO XTREAM ──────────────────────────────────────────
@Preview(name = "04 Login · Xtream DNS Form", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_04_XtreamForm() {
    PreviewWrapper {
        LoginScreenContent(
            backgroundPosters = java.util.ArrayList<String>(),
            username = "usuario", onUsernameChange = {},
            password = "senha", onPasswordChange = {},
            serverUrl = "dns.exemplo.com", onServerUrlChange = {},
            resaleCode = "", onResaleCodeChange = {},
            selectedMethod = LoginMethod.XTREAM, onMethodChange = {},
            showServerDialog = false, onShowServerDialogChange = {},
            showResaleDialog = false, onShowResaleDialogChange = {},
            deviceMac = "00:11:22:33:44:55", deviceKey = "00112233",
            uiState = LoginUiState.Idle,
            loadingText = "Aguarde...",
            expirationWarning = null, testStartedWarning = null,
            onLoginSuccess = {}
        )
    }
}

// ── 5. LOADING (popup sobreposto) ──────────────────────────────────
@Preview(name = "05 Login · Loading Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_05_LoadingDialog() {
    PreviewWrapper {
        MaxxLoadingDialog(text = "Buscando link de teste grátis...")
    }
}

// ── 6. ERRO (popup sobreposto) ─────────────────────────────────────
@Preview(name = "06 Login · Error Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_06_ErrorDialog() {
    PreviewWrapper {
        LoginErrorDialog(
            message = "Credenciais inválidas ou conta expirada, entre em contato com seu revendedor.",
            onDismiss = {}
        )
    }
}

// ── 7. MODAL CÓDIGO DE REVENDA (pré-teste) ─────────────────────────
@Preview(name = "07 Login · Resale Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_07_ResaleDialog() {
    PreviewWrapper {
        MaxxResaleCodeDialog(
            onConfirm = {},
            onSkip = {},
            onDismiss = {}
        )
    }
}

// ── 8. MODAL DE EXPIRAÇÃO ─────────────────────────────────────────
@Preview(name = "08 Login · Expiration Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_08_ExpirationDialog() {
    PreviewWrapper {
        PlansAccountDialog(
            onLogout = {},
            onDismiss = {},
            plans = emptyList(),
            isLoading = false,
            isForceBlock = true,
            onPlanSelected = {}
        )
    }
}

// ── 9. MODAL DE TESTE INICIADO ───────────────────────────────────
@Preview(name = "09 Login · Test Started Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_09_TestStartedDialog() {
    PreviewWrapper {
        MaxxTestStartedDialog(
            expDate = "2026-07-04 00:23",
            username = "admin",
            password = "password",
            onLogout = {},
            onDismiss = {}
        )
    }
}

// ── 10. SERVER CONFIG DIALOG (manual) ─────────────────────────────
@Preview(name = "10 Login · Server Config Dialog", device = TV_DEVICE, showBackground = true)
@Composable
fun Login_10_ServerConfigDialog() {
    PreviewWrapper {
        ServerConfigDialog(
            viewModel = null,
            initialServer = "",
            onServerSaved = {},
            onDismiss = {},
            onLoginSuccess = {}
        )
    }
}
