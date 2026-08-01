package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ActivityHistorySheet
import com.example.ui.components.AppTopBar
import com.example.ui.components.BcaWebView
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.theme.BcaMboosterTheme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BcaMboosterTheme {
                val currentUrl by viewModel.currentUrl.collectAsStateWithLifecycle()
                val pageTitle by viewModel.pageTitle.collectAsStateWithLifecycle()
                val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
                val loadingProgress by viewModel.loadingProgress.collectAsStateWithLifecycle()
                val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                val syncState by viewModel.syncState.collectAsStateWithLifecycle()
                val bannerEvent by viewModel.bannerEvent.collectAsStateWithLifecycle()
                val reloadTrigger by viewModel.reloadTrigger.collectAsStateWithLifecycle()
                val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()

                var showHistorySheet by remember { mutableStateOf(false) }
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        BcaWebView(
                            url = currentUrl,
                            isOnline = isOnline,
                            reloadTrigger = reloadTrigger,
                            isLoading = isLoading,
                            loadingProgress = loadingProgress,
                            onPageStarted = { url ->
                                viewModel.onPageStarted(url)
                            },
                            onPageFinished = { url, title ->
                                viewModel.onPageFinished(url, title)
                            },
                            onProgressChanged = { progress ->
                                viewModel.onProgressChanged(progress)
                            },
                            onReloadRequested = {
                                viewModel.triggerManualSync()
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        NetworkStatusBanner(
                            bannerEvent = bannerEvent,
                            onDismiss = { viewModel.dismissBanner() },
                            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
                        )
                    }

                    if (showHistorySheet) {
                        ActivityHistorySheet(
                            sheetState = sheetState,
                            logs = activityLogs,
                            isOnline = isOnline,
                            onSyncNow = {
                                viewModel.triggerManualSync()
                            },
                            onClearLogs = {
                                viewModel.clearHistory()
                            },
                            onDismiss = {
                                showHistorySheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}
