package com.imaginaia.segura.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imaginaia.segura.data.ArtStyle
import com.imaginaia.segura.data.AspectRatioOption
import com.imaginaia.segura.data.HordeModelStat
import com.imaginaia.segura.data.ImageProvider
import com.imaginaia.segura.data.QualityPreset
import com.imaginaia.segura.data.SafeHordeModels
import com.imaginaia.segura.data.SavedImageRecord
import com.imaginaia.segura.ui.theme.EmeraldSafe
import com.imaginaia.segura.ui.theme.IndigoPrimary
import com.imaginaia.segura.ui.theme.VioletSecondary
import com.imaginaia.segura.viewmodel.MainUiState

private val promptSuggestions = listOf(
    "Atardecer realista en las islas Galápagos con tortugas marinas",
    "Calle colonial de Quito bajo la lluvia, reflejos cálidos",
    "Gato astronauta mirando la Tierra desde una estación espacial",
    "Cabaña acogedora en los Andes nevados al amanecer",
    "Café espresso humeante sobre mesa de madera, luz natural"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    state: MainUiState,
    onPromptChange: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onAutoTranslateToggle: (Boolean) -> Unit,
    onStyleSelect: (ArtStyle) -> Unit,
    onRatioSelect: (AspectRatioOption) -> Unit,
    onQualitySelect: (QualityPreset) -> Unit,
    onExtraNegativeChange: (String) -> Unit,
    onSeedChange: (String) -> Unit,
    onClearSeed: () -> Unit,
    onProviderSelect: (ImageProvider) -> Unit,
    onHordeModelSelect: (String) -> Unit,
    onRefreshHordeStats: () -> Unit,
    onGenerateClick: () -> Unit,
    onCancelClick: () -> Unit,
    onSaveToGallery: (SavedImageRecord) -> Unit,
    onShare: (SavedImageRecord) -> Unit,
    onOpenViewer: (SavedImageRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }
    val currentModel = SafeHordeModels.byId(state.selectedHordeModelId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val currentResult = state.currentResult
        when {
            state.isGenerating -> {
                GeneratingStatusCard(
                    statusText = state.progress?.statusText ?: "Generando imagen...",
                    waitSeconds = state.progress?.waitSeconds,
                    elapsedSeconds = state.progress?.elapsedSeconds ?: 0,
                    onCancelClick = onCancelClick
                )
            }

            currentResult != null -> {
                GeneratedResultCard(
                    record = currentResult,
                    onSaveToGallery = { onSaveToGallery(currentResult) },
                    onShare = { onShare(currentResult) },
                    onOpenViewer = { onOpenViewer(currentResult) },
                    onRegenerate = onGenerateClick
                )
            }

            else -> {
                EmptyCanvasHero(onSuggestionClick = onSuggestionClick)
            }
        }

        AnimatedVisibility(visible = state.errorMessage != null) {
            state.errorMessage?.let { msg ->
                AlertBannerCard(
                    message = msg,
                    isSafetyError = state.isSafetyError,
                    showSwitchToHorde = state.canSuggestSwitchToHorde,
                    onSwitchToHorde = { onProviderSelect(ImageProvider.AI_HORDE) }
                )
            }
        }

        // Prompt input card + ES->EN toggle
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Describe tu imagen",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${state.prompt.length}/500",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = onPromptChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text("Ej: Retrato realista de un perro golden retriever en un parque otoñal...")
                    },
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        if (state.prompt.isNotEmpty()) {
                            IconButton(onClick = { onPromptChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Limpiar texto"
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Traducir ES → EN automáticamente",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Mejora el realismo en modelos SDXL/Flux",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.autoTranslate,
                        onCheckedChange = onAutoTranslateToggle
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = EmeraldSafe,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Moderación obligatoria antes y después de traducir.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick idea chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Ideas rápidas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                promptSuggestions.forEach { idea ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSuggestionClick(idea) }
                    ) {
                        Text(
                            text = idea,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Style selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Estilo visual",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArtStyle.entries.forEach { style ->
                    FilterChip(
                        selected = state.selectedStyle == style,
                        onClick = { onStyleSelect(style) },
                        label = { Text(style.displayName) }
                    )
                }
            }
        }

        // Aspect ratio selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Formato",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioOption.entries.forEach { ratio ->
                    FilterChip(
                        selected = state.selectedRatio == ratio,
                        onClick = { onRatioSelect(ratio) },
                        label = { Text(ratio.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Collapsible creative controls card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { advancedExpanded = !advancedExpanded }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Controles creativos",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = buildString {
                                    append(state.selectedQuality.displayName)
                                    if (state.seedInput.isNotBlank()) append(" · Semilla ${state.seedInput}")
                                    if (state.extraNegativePrompt.isNotBlank()) append(" · Negativo extra")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null
                    )
                }

                AnimatedVisibility(visible = advancedExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Calidad (pasos de IA)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QualityPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = state.selectedQuality == preset,
                                        onClick = { onQualitySelect(preset) },
                                        label = { Text(preset.displayName, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.seedInput,
                            onValueChange = onSeedChange,
                            label = { Text("Semilla / Seed (opcional)") },
                            placeholder = { Text("Vacío = aleatoria") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                if (state.seedInput.isNotEmpty()) {
                                    IconButton(onClick = onClearSeed) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Semilla aleatoria")
                                    }
                                }
                            }
                        )

                        OutlinedTextField(
                            value = state.extraNegativePrompt,
                            onValueChange = onExtraNegativeChange,
                            label = { Text("Evitar en la imagen (opcional)") },
                            placeholder = { Text("Ej: texto borroso, dedos extra, marca de agua") },
                            supportingText = {
                                Text("Se añade siempre al filtro de seguridad obligatorio.")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        // Free provider selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Motor gratuito",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ImageProvider.entries.forEach { provider ->
                    val selected = state.selectedProvider == provider
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onProviderSelect(provider) },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = provider.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        // SFW model picker with live queue stats for AI Horde
        AnimatedVisibility(visible = state.selectedProvider == ImageProvider.AI_HORDE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = modelMenuExpanded,
                        onExpandedChange = { modelMenuExpanded = !modelMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = formatModelLabel(currentModel, state.hordeStats),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Modelo seguro (cola en vivo)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelMenuExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = modelMenuExpanded,
                            onDismissRequest = { modelMenuExpanded = false }
                        ) {
                            SafeHordeModels.options.forEach { option ->
                                val badge = formatStatBadge(option, state.hordeStats)
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = option.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            if (badge != null) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSafe
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onHordeModelSelect(option.id)
                                        modelMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onRefreshHordeStats,
                        enabled = !state.isRefreshingStats
                    ) {
                        if (state.isRefreshingStats) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Actualizar tiempos de cola"
                            )
                        }
                    }
                }

                val bestStat = SafeHordeModels.bestLiveOrder(state.hordeStats)
                    .firstOrNull()
                    ?.let { state.hordeStats[it] }
                if (bestStat != null && bestStat.workers > 0) {
                    Text(
                        text = "Más rápido ahora: ${bestStat.name} (${bestStat.workers} GPUs · ~${formatEta(bestStat.etaSeconds)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onGenerateClick,
            enabled = !state.isGenerating && state.prompt.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
        ) {
            val enabled = !state.isGenerating && state.prompt.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = if (enabled) {
                            Brush.horizontalGradient(listOf(IndigoPrimary, VioletSecondary))
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (state.isGenerating) "Generando..." else "Generar imagen gratis",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun EmptyCanvasHero(onSuggestionClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            IndigoPrimary.copy(alpha = 0.92f),
                            VioletSecondary.copy(alpha = 0.88f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Crea sin pagar · v1.1",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = "Ahora con traducción automática ES → EN, tiempos de cola en vivo, calidad ajustable, semilla fija y auto-reintento en Pollinations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { onSuggestionClick(promptSuggestions.first()) },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Probar ejemplo: Galápagos")
                }
            }
        }
    }
}

@Composable
private fun GeneratingStatusCard(
    statusText: String,
    waitSeconds: Int?,
    elapsedSeconds: Int,
    onCancelClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(44.dp),
                strokeWidth = 4.dp
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val meta = buildString {
                if (waitSeconds != null && waitSeconds > 0) {
                    append("Espera est.: ${formatEta(waitSeconds)}")
                }
                if (elapsedSeconds > 0) {
                    if (isNotEmpty()) append(" · ")
                    append("Transcurrido: ${formatEta(elapsedSeconds)}")
                }
            }
            Text(
                text = meta.ifEmpty { "Los servidores gratuitos no cobran pero pueden tardar unos momentos." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onCancelClick, shape = RoundedCornerShape(12.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cancelar")
            }
        }
    }
}

@Composable
private fun GeneratedResultCard(
    record: SavedImageRecord,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onOpenViewer: () -> Unit,
    onRegenerate: () -> Unit
) {
    val bitmap = rememberLocalImageBitmap(record.filePath, maxDimension = 1280)
    val ratio = (record.width.toFloat() / record.height.coerceAtLeast(1)).coerceIn(0.6f, 1.8f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onOpenViewer),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = record.prompt,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = record.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!record.translatedPrompt.isNullOrBlank()) {
                    Text(
                        text = "EN: ${record.translatedPrompt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = buildString {
                        append("${record.providerName} · ${record.modelName} · ${record.width}×${record.height}")
                        if (record.seedUsed != null) append(" · Seed ${record.seedUsed}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onSaveToGallery) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guardar")
                    }
                    TextButton(onClick = onShare) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Compartir")
                    }
                    IconButton(onClick = onOpenViewer) {
                        Icon(Icons.Outlined.Fullscreen, contentDescription = "Ampliar")
                    }
                    IconButton(onClick = onRegenerate) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Regenerar")
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertBannerCard(
    message: String,
    isSafetyError: Boolean,
    showSwitchToHorde: Boolean,
    onSwitchToHorde: () -> Unit
) {
    val containerColor = MaterialTheme.colorScheme.errorContainer
    val contentColor = MaterialTheme.colorScheme.onErrorContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isSafetyError) Icons.Outlined.Security else Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSafetyError) "Bloqueado por filtro de seguridad" else "Aviso del servidor",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
            if (showSwitchToHorde) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onSwitchToHorde,
                    colors = ButtonDefaults.textButtonColors(contentColor = contentColor)
                ) {
                    Text("Cambiar a AI Horde (gratis)")
                }
            }
        }
    }
}

private fun formatModelLabel(
    option: SafeHordeModels.ModelOption,
    stats: Map<String, HordeModelStat>
): String {
    val badge = formatStatBadge(option, stats)
    return if (badge != null) "${option.displayName} · $badge" else option.displayName
}

private fun formatStatBadge(
    option: SafeHordeModels.ModelOption,
    stats: Map<String, HordeModelStat>
): String? {
    if (stats.isEmpty()) return null
    val best = option.models.mapNotNull { stats[it] }
        .filter { it.workers > 0 }
        .minByOrNull { if (it.etaSeconds > 0) it.etaSeconds else Int.MAX_VALUE }
        ?: return null
    return if (best.etaSeconds > 0) {
        "${best.workers} GPUs · ~${formatEta(best.etaSeconds)}"
    } else {
        "${best.workers} GPUs"
    }
}

private fun formatEta(seconds: Int): String {
    val mins = seconds / 60
    val rem = seconds % 60
    return when {
        mins >= 60 -> "${mins / 60} h ${mins % 60} min"
        mins > 0 -> "$mins min $rem s"
        else -> "$rem s"
    }
}
