package com.mplayer.pro.core.utils

import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.FinancePlanSource
import com.mplayer.pro.core.utils.PlansResolver.plansOrEmpty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [002 · Bloco E] E-JVM-01…10 — PlansResolver canônico.
 * Prova: fonte por contexto, Loading/Empty/Error/Unavailable distintos,
 * sem vazamento de planos entre fluxos, retry faz nova resolução.
 */
class PlansResolverTest {

    private fun plan(id: String) = FinancePlan(
        id = id, name = "P$id", price = 10.0, durationDays = 30,
        maxConnections = 1, badgeText = null, isCarouselHighlight = false,
        source = FinancePlanSource.PANEL,
    )

    // E-JVM-01: PASSWORD -> fonte FINANCE_PLANS
    @Test
    fun `E01 password usa finance plans`() {
        var used: PlansResolver.PlansSource? = null
        kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("password", "") { src -> used = src; Result.success(listOf(plan("a"))) }
        }
        assertEquals(PlansResolver.PlansSource.FINANCE_PLANS, used)
    }

    // E-JVM-02: CODE -> fonte FINANCE_PLANS com codigo validado presente
    @Test
    fun `E02 code usa finance plans com codigo`() {
        var used: PlansResolver.PlansSource? = null
        kotlinx.coroutines.runBlocking {
            val r = PlansResolver.resolve("code", "REV123") { src -> used = src; Result.success(listOf(plan("a"))) }
            assertTrue(r is PlansResolver.Outcome.Success)
        }
        assertEquals(PlansResolver.PlansSource.FINANCE_PLANS, used)
    }

    // E-JVM-03: XTREAM -> APP_PACKAGES
    @Test
    fun `E03 xtream usa app packages`() {
        var used: PlansResolver.PlansSource? = null
        kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("xtream", "") { src -> used = src; Result.success(listOf(plan("a"))) }
        }
        assertEquals(PlansResolver.PlansSource.APP_PACKAGES, used)
    }

    // E-JVM-04: Loading != Empty (Loading nunca e Success vazio)
    @Test
    fun `E04 loading distinto de empty`() {
        val loading: PlansResolver.Outcome = PlansResolver.Outcome.Loading
        val empty: PlansResolver.Outcome = PlansResolver.Outcome.Empty
        assertTrue(loading !is PlansResolver.Outcome.Success)
        assertTrue(empty !is PlansResolver.Outcome.Loading)
        assertEquals(0, empty.plansOrEmpty.size)
        // Loading nao carrega lista; Empty e resultado de sucesso vazio
        assertEquals(0, loading.plansOrEmpty.size)
        assertTrue(loading !== empty)
    }

    // E-JVM-05: Error != Empty
    @Test
    fun `E05 erro nao colapsa em empty`() {
        val o = PlansResolver.classify(Result.failure(Exception("boom")))
        assertTrue(o is PlansResolver.Outcome.Error)
        assertTrue(o !is PlansResolver.Outcome.Empty)
        assertEquals("boom", (o as PlansResolver.Outcome.Error).message)
    }

    // E-JVM-06: Unavailable != Empty (CODE sem revendedor)
    @Test
    fun `E06 code sem revendedor e unavailable`() {
        val o = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("code", "   ") { Result.success(listOf(plan("a"))) }
        }
        assertTrue(o is PlansResolver.Outcome.Unavailable)
        assertTrue(o !is PlansResolver.Outcome.Empty)
    }

    // E-JVM-07: sucesso com lista realmente vazia -> Empty
    @Test
    fun `E07 sucesso vazio e empty`() {
        val o = PlansResolver.classify(Result.success(emptyList()))
        assertTrue(o is PlansResolver.Outcome.Empty)
    }

    // E-JVM-08: CODE rev A -> PASSWORD: sem vazamento (resolucao nova por contexto)
    @Test
    fun `E08 troca code para password nao vaza planos`() {
        val plansA = listOf(plan("A1"), plan("A2"))
        // contexto CODE carrega A
        val rCode = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("code", "REV_A") { Result.success(plansA) }
        }
        assertEquals(2, rCode.plansOrEmpty.size)
        // troca para PASSWORD: fetch do contexto atual devolve planos proprios (nao A)
        val rPass = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("password", "") { Result.success(listOf(plan("GEN"))) }
        }
        assertEquals(1, rPass.plansOrEmpty.size)
        assertEquals("GEN", (rPass as PlansResolver.Outcome.Success).plans.first().id)
        assertTrue(rPass.plansOrEmpty.none { it.id.startsWith("A") })
    }

    // E-JVM-09: CODE rev A -> XTREAM: sem vazamento
    @Test
    fun `E09 troca code para xtream nao vaza planos`() {
        val plansA = listOf(plan("A1"))
        kotlinx.coroutines.runBlocking { PlansResolver.resolve("code", "REV_A") { Result.success(plansA) } }
        val rX = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("xtream", "") { Result.success(listOf(plan("PKG"))) }
        }
        assertEquals("PKG", (rX as PlansResolver.Outcome.Success).plans.first().id)
        assertTrue(rX.plansOrEmpty.none { it.id.startsWith("A") })
    }

    // E-JVM-10: retry apos Error faz nova resolucao
    @Test
    fun `E10 retry apos erro resolve de novo`() {
        var calls = 0
        val o1 = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("password", "") { calls++; Result.failure(Exception("rede")) }
        }
        assertTrue(o1 is PlansResolver.Outcome.Error)
        val o2 = kotlinx.coroutines.runBlocking {
            PlansResolver.resolve("password", "") { calls++; Result.success(listOf(plan("ok"))) }
        }
        assertTrue(o2 is PlansResolver.Outcome.Success)
        assertEquals(2, calls)
    }
}
