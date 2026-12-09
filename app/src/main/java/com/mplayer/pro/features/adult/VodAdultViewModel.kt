package com.mplayer.pro.features.adult

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.api.Category
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance

/**
 * ViewModel oficial da plataforma MAXX ADULTOS / HOT.
 * Gerencia o carregamento reativo via AdultRepository (integrado ao MaxxControl X e fallback Xtream),
 * filtragem por abas (Início/Todos, Filmes, Séries), seleção do Hero dinâmico e estados de tela.
 */
class VodAdultViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    private val xtreamRepository: XtreamRepository by instance()
    private val adultRepository by lazy { AdultRepository(xtreamRepository) }

    private val _rawCategories = MutableStateFlow<List<Category>>(emptyList())
    
    private val _adultCategories = MutableStateFlow<List<Category>>(emptyList())
    val adultCategories: StateFlow<List<Category>> = _adultCategories.asStateFlow()

    private val _heroItem = MutableStateFlow<ContentItem?>(null)
    val heroItem: StateFlow<ContentItem?> = _heroItem.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _activeTab = MutableStateFlow("ALL")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    fun loadAdultContent() {
        if (_isLoading.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val catalog = adultRepository.getAdultCatalog()
                _rawCategories.value = catalog
                applyFilter(_activeTab.value)

                // Seleciona Hero dinâmico exatamente como no Web: primeiro item com backdrop ou o primeiro geral
                val allItems = catalog.flatMap { it.items }
                val hero = allItems.firstOrNull { !it.backdropUrl.isNullOrBlank() } ?: allItems.firstOrNull()
                _heroItem.value = hero

            } catch (e: Exception) {
                _errorMessage.value = "Falha ao carregar catálogo HOT: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectTab(tab: String) {
        _activeTab.value = tab
        applyFilter(tab)
    }

    private fun applyFilter(tab: String) {
        val raw = _rawCategories.value
        _adultCategories.value = when (tab) {
            "MOVIE" -> raw.mapNotNull { cat ->
                val movies = cat.items.filter { it.type == com.mplayer.pro.network.api.ContentType.MOVIE }
                if (movies.isNotEmpty()) cat.copy(items = movies) else null
            }
            "SERIES" -> raw.mapNotNull { cat ->
                val series = cat.items.filter { it.type == com.mplayer.pro.network.api.ContentType.SERIES }
                if (series.isNotEmpty()) cat.copy(items = series) else null
            }
            else -> raw
        }
    }
}
