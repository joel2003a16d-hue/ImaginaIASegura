package com.imaginaia.segura

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imaginaia.segura.ui.screens.CreateScreen
import com.imaginaia.segura.ui.screens.FullScreenImageDialog
import com.imaginaia.segura.ui.screens.GalleryScreen
import com.imaginaia.segura.ui.screens.SettingsScreen
import com.imaginaia.segura.ui.theme.EmeraldSafe
import com.imaginaia.segura.ui.theme.ImaginaIASeguraTheme
import com.imaginaia.segura.viewmodel.AppTab
import com.imaginaia.segura.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ImaginaIASeguraTheme {
                ImaginaIAApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImaginaIAApp(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeStatusMessage()
        }
    }

    val shareRecord: (com.imaginaia.segura.data.SavedImageRecord) -> Unit = { record ->
        runCatching {
            val intent = vm.galleryRepo.createShareIntent(record)
            context.startActivity(Intent.createChooser(intent, "Compartir imagen"))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ImaginaIA Segura",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    Surface(
                        color = EmeraldSafe.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Filtro activo",
                                tint = EmeraldSafe,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Filtro ON",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSafe
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.currentTab == AppTab.CREATE,
                    onClick = { vm.selectTab(AppTab.CREATE) },
                    icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                    label = { Text("Crear") }
                )
                NavigationBarItem(
                    selected = state.currentTab == AppTab.GALLERY,
                    onClick = { vm.selectTab(AppTab.GALLERY) },
                    icon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
                    label = { Text("Galería") }
                )
                NavigationBarItem(
                    selected = state.currentTab == AppTab.SETTINGS,
                    onClick = { vm.selectTab(AppTab.SETTINGS) },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text("Ajustes") }
                )
            }
        }
    ) { innerPadding ->
        when (state.currentTab) {
            AppTab.CREATE -> CreateScreen(
                state = state,
                onPromptChange = vm::updatePrompt,
                onSuggestionClick = vm::applySuggestion,
                onAutoTranslateToggle = vm::toggleAutoTranslate,
                onStyleSelect = vm::selectStyle,
                onRatioSelect = vm::selectRatio,
                onQualitySelect = vm::selectQuality,
                onExtraNegativeChange = vm::updateExtraNegativePrompt,
                onSeedChange = vm::updateSeedInput,
                onClearSeed = vm::clearSeed,
                onProviderSelect = vm::selectProvider,
                onHordeModelSelect = vm::selectHordeModel,
                onRefreshHordeStats = vm::refreshHordeStats,
                onGenerateClick = vm::generateImage,
                onCancelClick = vm::cancelGeneration,
                onSaveToGallery = vm::exportToGallery,
                onShare = shareRecord,
                onOpenViewer = vm::openViewer,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.GALLERY -> GalleryScreen(
                records = state.gallery,
                onSelectRecord = vm::openViewer,
                onClearHistory = vm::clearHistory,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.SETTINGS -> SettingsScreen(
                state = state,
                onAiHordeKeyChange = vm::updateAiHordeApiKey,
                onPollinationsKeyChange = vm::updatePollinationsApiKey,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    state.viewerRecord?.let { record ->
        FullScreenImageDialog(
            record = record,
            onDismiss = { vm.openViewer(null) },
            onSave = { vm.exportToGallery(record) },
            onShare = { shareRecord(record) },
            onReusePrompt = { vm.reusePrompt(record, includeSeed = true) },
            onDelete = { vm.deleteRecord(record) }
        )
    }
}
