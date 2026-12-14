package com.mplayer.pro.features.tv

import android.app.Application
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.mplayer.pro.network.api.XtreamStream
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

/**
 * Gate 1 — Teste de reprodução e regressão para BUG-20261210-R12X (R12).
 *
 * Comprova em runtime real do Compose (`ComposerImpl` + `Recomposer`) que
 * `MaxxSoccerGameDetailsColumn` deve manter a pilha de grupos balanceada
 * (sem `ArrayIndexOutOfBoundsException` em `Stack.pop`) nos 3 estados:
 *  1. `entry == null`
 *  2. `entry.info.isScheduledPlaceholder == true`
 *  3. jogo normal (`isScheduledPlaceholder == false`)
 *  4. transições repetidas entre os 3 estados (30+ ciclos).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], application = Application::class)
class MaxxSoccerGameDetailsColumnBalanceTest {

    private fun invokeMaxxSoccerGameDetailsColumn(
        entry: DashboardGameEntry?,
        isVisible: Boolean,
        isActive: Boolean,
        focusRequester: FocusRequester,
        onBack: () -> Unit,
        onSelect: (DashboardGameEntry) -> Unit,
        composer: Composer,
        changed: Int
    ) {
        val ktClass = Class.forName("com.mplayer.pro.features.tv.MaxxDashboardKt")
        val method = ktClass.getDeclaredMethod(
            "MaxxSoccerGameDetailsColumn",
            DashboardGameEntry::class.java,
            Boolean::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType,
            FocusRequester::class.java,
            Function0::class.java,
            Function1::class.java,
            Composer::class.java,
            Int::class.javaPrimitiveType
        )
        method.isAccessible = true
        try {
            method.invoke(
                null,
                entry,
                isVisible,
                isActive,
                focusRequester,
                onBack,
                onSelect,
                composer,
                changed
            )
        } catch (e: java.lang.reflect.InvocationTargetException) {
            throw e.targetException ?: e
        }
    }

    private fun sampleChannel(name: String, number: Int = 1): ChannelGroup = ChannelGroup(
        baseName = name,
        logo = "",
        categoryId = "eventos_dia",
        categoryName = "JOGOS DO DIA",
        variants = listOf(
            XtreamStream(
                num = number,
                name = "$name FHD",
                stream_type = "live",
                stream_id = 1000 + number,
                stream_icon = null,
                category_id = "eventos_dia"
            )
        ),
        number = number
    )

    private fun placeholderEntry(): DashboardGameEntry = DashboardGameEntry(
        channel = sampleChannel("A Fazenda 18 Mosaico", number = 10),
        match = null,
        info = DashboardGameInfo(
            league = "JOGOS DO DIA",
            homeTeam = "JOGOS AGENDADOS",
            awayTeam = "",
            homeLogoUrl = null,
            awayLogoUrl = null,
            time = "EM BREVE",
            statusLabel = "EM BREVE",
            source = "A Fazenda 18 Mosaico FHD",
            dateLabel = "Hoje",
            isScheduledPlaceholder = true
        )
    )

    private fun normalGameEntry(): DashboardGameEntry = DashboardGameEntry(
        channel = sampleChannel("FLAMENGO X PALMEIRAS 21:30", number = 11),
        match = null,
        info = DashboardGameInfo(
            league = "BRASILEIRAO",
            homeTeam = "FLAMENGO",
            awayTeam = "PALMEIRAS",
            homeLogoUrl = null,
            awayLogoUrl = null,
            time = "21:30",
            statusLabel = "AO VIVO",
            source = "PREMIERE 1 FHD",
            dateLabel = "Hoje",
            isScheduledPlaceholder = false
        )
    )

    private fun composeAndPump(content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent(content = content)
        val root = activity.window.decorView
        val widthSpec = View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY)
        root.measure(widthSpec, heightSpec)
        root.layout(0, 0, 1280, 720)
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(root)
    }

    @Test
    fun entryNull_mustComposeWithoutComposerStackPop() {
        val requester = FocusRequester()
        composeAndPump {
            // Invoca via CurrentComposer dentro da composição real do ComposeView
            @Suppress("UNUSED_VARIABLE")
            val composer = androidx.compose.runtime.currentComposer
            invokeMaxxSoccerGameDetailsColumn(
                entry = null,
                isVisible = true,
                isActive = false,
                focusRequester = requester,
                onBack = {},
                onSelect = {},
                composer = composer,
                changed = 0
            )
        }
    }

    @Test
    fun scheduledPlaceholder_mustComposeWithoutComposerStackPop() {
        val requester = FocusRequester()
        val entry = placeholderEntry()
        composeAndPump {
            val composer = androidx.compose.runtime.currentComposer
            invokeMaxxSoccerGameDetailsColumn(
                entry = entry,
                isVisible = true,
                isActive = false,
                focusRequester = requester,
                onBack = {},
                onSelect = {},
                composer = composer,
                changed = 0
            )
        }
    }

    @Test
    fun normalGame_mustComposeWithoutComposerStackPop() {
        val requester = FocusRequester()
        val entry = normalGameEntry()
        composeAndPump {
            val composer = androidx.compose.runtime.currentComposer
            invokeMaxxSoccerGameDetailsColumn(
                entry = entry,
                isVisible = true,
                isActive = true,
                focusRequester = requester,
                onBack = {},
                onSelect = {},
                composer = composer,
                changed = 0
            )
        }
    }

    @Test
    fun repeatedTransitionsAcrossAllThreeStates_35Cycles_mustNotCorruptComposerStack() {
        val requester = FocusRequester()
        val states = listOf(null, placeholderEntry(), normalGameEntry())
        var currentEntry by mutableStateOf<DashboardGameEntry?>(states[0])

        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            val composer = androidx.compose.runtime.currentComposer
            invokeMaxxSoccerGameDetailsColumn(
                entry = currentEntry,
                isVisible = true,
                isActive = currentEntry?.info?.isScheduledPlaceholder == false,
                focusRequester = requester,
                onBack = {},
                onSelect = {},
                composer = composer,
                changed = 0
            )
        }

        val root = activity.window.decorView
        val wSpec = View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY)

        for (cycle in 1..35) {
            for (st in states) {
                currentEntry = st
                shadowOf(Looper.getMainLooper()).idle()
                root.measure(wSpec, hSpec)
                root.layout(0, 0, 1280, 720)
                shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }
}
