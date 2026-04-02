package com.tvmaxx.pro.features.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.core.utils.SessionManager
import com.tvmaxx.pro.database.entities.ProfileEntity
import com.tvmaxx.pro.network.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

class ProfileViewModel : ViewModel(), DIAware {
    override val di by lazy { 
        try {
            (MaxxApplication.instance).di 
        } catch (e: Exception) {
            // Fallback para evitar crash se a instância não estiver pronta
            org.kodein.di.DI { 
                import(org.kodein.di.android.x.androidXModule(MaxxApplication.instance))
            }
        }
    }
    
    private val repository: ProfileRepository by instance()

    private val _profiles = MutableStateFlow<List<ProfileEntity>>(emptyList())
    val profiles: StateFlow<List<ProfileEntity>> = _profiles.asStateFlow()

    private val _selectedProfileId = MutableStateFlow<Int>(SessionManager.getActiveProfileId())
    val selectedProfileId: StateFlow<Int> = _selectedProfileId.asStateFlow()

    init {
        loadProfiles()
    }

    private fun loadProfiles() {
        viewModelScope.launch {
            repository.getAllProfiles().collectLatest {
                _profiles.value = it
            }
        }
    }

    fun addProfile(name: String, avatarUrl: String?, isKids: Boolean = false) {
        viewModelScope.launch {
            repository.addProfile(name, avatarUrl, isKids)
        }
    }

    fun updateProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile)
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
        }
    }

    fun selectProfile(profile: ProfileEntity) {
        _selectedProfileId.value = profile.id
        SessionManager.saveActiveProfile(profile.id, profile.name, profile.avatarUrl)
    }

    fun selectProfileById(id: Int, name: String, avatarUrl: String?) {
        _selectedProfileId.value = id
        SessionManager.saveActiveProfile(id, name, avatarUrl)
    }
}
