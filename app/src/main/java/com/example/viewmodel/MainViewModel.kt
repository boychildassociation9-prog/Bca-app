package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityRepository
import com.example.data.AppDatabase
import com.example.data.UserActivityLog
import com.example.network.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SyncState {
    IDLE,
    SYNCING,
    JUST_SYNCED,
    OFFLINE
}

data class BannerEvent(
    val message: String,
    val isError: Boolean = false,
    val durationMs: Long = 4000L
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val HOME_URL = "https://bcaboo.lovable.app/"
    }

    private val repository: ActivityRepository
    private val networkMonitor: NetworkMonitor

    val isOnline: StateFlow<Boolean>

    private val _currentUrl = MutableStateFlow(HOME_URL)
    val currentUrl: StateFlow<String> = _currentUrl.asStateFlow()

    private val _pageTitle = MutableStateFlow("bca Mbooster")
    val pageTitle: StateFlow<String> = _pageTitle.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0)
    val loadingProgress: StateFlow<Int> = _loadingProgress.asStateFlow()

    private val _syncState = MutableStateFlow(SyncState.IDLE)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _bannerEvent = MutableStateFlow<BannerEvent?>(null)
    val bannerEvent: StateFlow<BannerEvent?> = _bannerEvent.asStateFlow()

    private val _reloadTrigger = MutableStateFlow(0)
    val reloadTrigger: StateFlow<Int> = _reloadTrigger.asStateFlow()

    val activityLogs: StateFlow<List<UserActivityLog>>

    private var previousOnlineState: Boolean? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ActivityRepository(database.activityDao())
        networkMonitor = NetworkMonitor(application)

        val initialOnlineState = networkMonitor.isCurrentlyOnline()
        isOnline = networkMonitor.isOnlineFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = initialOnlineState
        )

        activityLogs = repository.allLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Restore last URL if available
        viewModelScope.launch {
            val savedUrl = repository.getLastUrl()
            if (!savedUrl.isNullOrBlank()) {
                _currentUrl.value = savedUrl
            }
        }

        // Monitor Network Connectivity changes for auto-syncing seamlessly
        viewModelScope.launch {
            isOnline.collectLatest { online ->
                if (previousOnlineState != null && previousOnlineState != online) {
                    if (online) {
                        // User got back online!
                        _syncState.value = SyncState.SYNCING
                        _bannerEvent.value = BannerEvent("Back online! Auto-synchronizing user activity...", isError = false)
                        
                        // Log auto-reconnect activity
                        repository.logActivity(
                            url = _currentUrl.value,
                            title = _pageTitle.value,
                            actionType = "AUTO_RECONNECT",
                            isSynced = true,
                            details = "Network reconnected. Auto-sync dispatches queued activities."
                        )

                        // Perform auto sync
                        val count = repository.syncPendingActivities()
                        _syncState.value = SyncState.JUST_SYNCED
                        
                        // Trigger WebView reload to fetch latest online data seamlessly
                        _reloadTrigger.value = _reloadTrigger.value + 1

                        _bannerEvent.value = BannerEvent("Auto-synchronized $count offline activities seamlessly!", isError = false)
                    } else {
                        // Went offline
                        _syncState.value = SyncState.OFFLINE
                        _bannerEvent.value = BannerEvent("Offline mode: Operating from local cache & queuing activity.", isError = true)
                        
                        repository.logActivity(
                            url = _currentUrl.value,
                            title = _pageTitle.value,
                            actionType = "OFFLINE_MODE",
                            isSynced = false,
                            details = "Network disconnected. Offline caching active."
                        )
                    }
                }
                previousOnlineState = online
            }
        }
    }

    fun onPageStarted(url: String) {
        _currentUrl.value = url
        _isLoading.value = true
        
        viewModelScope.launch {
            repository.saveLastUrl(url)
            val online = isOnline.value
            repository.logActivity(
                url = url,
                title = _pageTitle.value,
                actionType = if (online) "PAGE_VISIT" else "OFFLINE_VISIT",
                isSynced = online,
                details = if (online) "Loaded online page" else "Queued page view while offline"
            )
        }
    }

    fun onPageFinished(url: String, title: String?) {
        _isLoading.value = false
        if (!title.isNullOrBlank() && title != "about:blank") {
            _pageTitle.value = title
        }
        _currentUrl.value = url

        viewModelScope.launch {
            repository.saveLastUrl(url)
        }
    }

    fun onProgressChanged(progress: Int) {
        _loadingProgress.value = progress
        if (progress >= 100) {
            _isLoading.value = false
        }
    }

    fun navigateToUrl(url: String) {
        _currentUrl.value = url
    }

    fun requestReload() {
        _reloadTrigger.value = _reloadTrigger.value + 1
        triggerManualSync()
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            _syncState.value = SyncState.SYNCING
            val syncedCount = repository.syncPendingActivities()
            _syncState.value = SyncState.JUST_SYNCED
            _bannerEvent.value = BannerEvent("Manual sync complete ($syncedCount activities synchronized)", isError = false)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearLogs()
            _bannerEvent.value = BannerEvent("Activity log cleared", isError = false)
        }
    }

    fun dismissBanner() {
        _bannerEvent.value = null
    }
}
