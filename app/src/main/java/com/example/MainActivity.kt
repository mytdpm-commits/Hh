package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.JarvisTab
import com.example.ui.components.JarvisBottomBar
import com.example.ui.components.JarvisNavRail
import com.example.ui.components.TopHudHeader
import com.example.ui.components.hudBackgroundBrush
import com.example.ui.screens.CommandsScreen
import com.example.ui.screens.HudScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.VoidObsidian
import com.example.viewmodel.JarvisViewModel

class MainActivity : ComponentActivity() {

    private var activeViewModel: JarvisViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            JarvisTheme {
                val vm: JarvisViewModel = viewModel(factory = JarvisViewModel.factory(this))
                activeViewModel = vm
                JarvisAppRoot(viewModel = vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        activeViewModel?.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        activeViewModel?.onAppResumed()
    }
}

@Composable
private fun JarvisAppRoot(viewModel: JarvisViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    val requestMicOrToggleListening = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val requestMicPermissionOnly = {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissToast()
        }
    }

    // Back press on secondary tabs returns smoothly to the main HUD dashboard
    BackHandler(enabled = uiState.currentTab != JarvisTab.HUD) {
        viewModel.selectTab(JarvisTab.HUD)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .background(hudBackgroundBrush)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useSideRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useSideRail) {
                        JarvisBottomBar(
                            currentTab = uiState.currentTab,
                            onTabSelected = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    if (useSideRail) {
                        JarvisNavRail(
                            currentTab = uiState.currentTab,
                            onTabSelected = viewModel::selectTab
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            TopHudHeader(
                                dateText = uiState.currentDateText,
                                timeText = uiState.currentTimeText,
                                aiStatus = uiState.aiStatus
                            )

                            AnimatedContent(
                                targetState = uiState.currentTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_content",
                                modifier = Modifier.weight(1f)
                            ) { tab ->
                                when (tab) {
                                    JarvisTab.HUD -> HudScreen(
                                        uiState = uiState,
                                        onMicClick = requestMicOrToggleListening,
                                        onStopClick = viewModel::stopAllActiveOperations,
                                        onRepeatClick = viewModel::repeatLastAssistantMessage,
                                        onTextChange = viewModel::updateTextInput,
                                        onSendText = viewModel::submitTextFromBar,
                                        onQuickCommand = viewModel::submitQuickCommand,
                                        onRetryError = viewModel::retryLastFailedPrompt,
                                        onApproveMemory = viewModel::approvePendingMemory,
                                        onDismissMemory = viewModel::dismissPendingMemory
                                    )
                                    JarvisTab.MEMORY -> MemoryScreen(
                                        uiState = uiState,
                                        onSearchChange = viewModel::updateMemorySearch,
                                        onFilterChange = viewModel::selectMemoryFilter,
                                        onSaveMemory = viewModel::saveManualMemory,
                                        onDeleteMemory = viewModel::deleteMemory
                                    )
                                    JarvisTab.COMMANDS -> CommandsScreen(
                                        uiState = uiState,
                                        onRunCommand = viewModel::submitQuickCommand,
                                        onShowToast = viewModel::showToast
                                    )
                                    JarvisTab.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        onSelectModel = viewModel::setSelectedModel,
                                        onSelectLanguage = viewModel::setLanguageMode,
                                        onSpeechRateChange = viewModel::setSpeechRate,
                                        onSpeechPitchChange = viewModel::setSpeechPitch,
                                        onAutoSpeakChange = viewModel::setAutoSpeak,
                                        onHandsFreeChange = { enabled ->
                                            if (enabled && !uiState.diagnostics.hasMicPermission) {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                            viewModel.setHandsFreeEnabled(enabled)
                                        },
                                        onContextWindowChange = viewModel::setContextWindowSize,
                                        onTestSpeech = viewModel::testTeluguSpeech,
                                        onRequestMicPermission = requestMicPermissionOnly,
                                        onClearHistory = viewModel::clearChatHistory
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
