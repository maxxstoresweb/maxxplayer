package com.mplayer.pro.core.utils

import com.mplayer.pro.network.repository.FinancePlan
import java.util.Locale

/**
 * [002 · Bloco E] Resolução canônica de planos por contexto atual.
 *
 * Regra-mãe: UMA lógica de resolução para os três pontos de UI
 * (botão Planos, modal pós-login, modal global da MainActivity).
 * A busca continua sendo `getFinancePlansForCurrentClient()`;
 * este objeto é a única classificação de resultado e a única
 * escolha de fonte por fluxo.
 *
 * Distinções obrigatórias (nunca colapsar em "lista vazia"):
 *  - Loading      : requisição em andamento
 *  - Success      : planos reais
 *  - Empty        : sucesso com lista realmente vazia
 *  - Error        : falha de API/técnica (retry faz sentido)
 *  - Unavailable  : contexto insuficiente (ex.: CODE sem revendedor)
 *
 * Sem Android, sem I/O próprio — testável em JVM.
 */
object PlansResolver {

    enum class PlansSource { FINANCE_PLANS, APP_PACKAGES }

    sealed class Outcome {
        object Loading : Outcome()
        data class Success(val plans: List<FinancePlan>) : Outcome()
        object Empty : Outcome()
        data class Error(val message: String) : Outcome()
        data class Unavailable(val reason: String) : Outcome()
    }

    val Outcome.plansOrEmpty: List<FinancePlan>
        get() = (this as? Outcome.Success)?.plans ?: emptyList()

    /** Fonte por fluxo: XTREAM → app-packages; PASSWORD/CODE → finance/plans. */
    fun sourceFor(planFlow: String?): PlansSource =
        if (planFlow?.trim()?.lowercase(Locale.US) == "xtream") PlansSource.APP_PACKAGES
        else PlansSource.FINANCE_PLANS

    /**
     * Resolve para o contexto atual. `fetch` é a busca canônica do repositório
     * (injetável para teste). Nunca lança: exceção vira Error.
     */
    suspend fun resolve(
        planFlow: String?,
        resellerCode: String?,
        fetch: suspend (PlansSource) -> Result<List<FinancePlan>>,
    ): Outcome {
        val flow = planFlow?.trim()?.lowercase(Locale.US).orEmpty()
        val code = resellerCode?.trim().orEmpty()
        if (flow == "code" && code.isEmpty()) {
            return Outcome.Unavailable("Código do revendedor é necessário para este fluxo.")
        }
        val source = sourceFor(flow)
        val result = try {
            fetch(source)
        } catch (e: Exception) {
            Result.failure(e)
        }
        return classify(result)
    }

    /** Classificação pura do Result da busca canônica. */
    fun classify(result: Result<List<FinancePlan>>): Outcome {
        val exception = result.exceptionOrNull()
        if (exception != null) {
            val message = exception.message?.takeIf { it.isNotBlank() }
                ?: "Não foi possível carregar os planos do painel."
            return Outcome.Error(message)
        }
        val plans = result.getOrNull().orEmpty()
        return if (plans.isEmpty()) Outcome.Empty else Outcome.Success(plans)
    }
}
