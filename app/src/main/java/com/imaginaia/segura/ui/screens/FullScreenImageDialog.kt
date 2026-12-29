package com.imaginaia.segura.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imaginaia.segura.data.SavedImageRecord

@Composable
fun FullScreenImageDialog(
    record: SavedImageRecord,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onReusePrompt: () -> Unit,
    onDelete: () -> Unit
) {
    val bitmap = rememberLocalImageBitmap(record.filePath, maxDimension = 1600)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = record.prompt,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 84.dp),
                    contentScale = ContentScale.Fit
                )
            }

            // Top close button
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Bottom details & action bar
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1E293B).copy(alpha = 0.92f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = record.prompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("${record.styleName} · ${record.providerName} · ${record.width}×${record.height}")
                            if (!record.qualityName.isNullOrBlank()) append(" · ${record.qualityName}")
                            if (record.seedUsed != null) append(" · Seed ${record.seedUsed}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.LightGray
                    )
                    if (!record.translatedPrompt.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "EN: ${record.translatedPrompt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA5B4FC)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onSave) {
                            Icon(Icons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", color = Color.White)
                        }
                        TextButton(onClick = onShare) {
                            Icon(Icons.Outlined.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartir", color = Color.White)
                        }
                        IconButton(onClick = onReusePrompt) {
                            Icon(Icons.Outlined.Edit, "Reusar prompt", tint = Color.White)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.DeleteOutline, "Eliminar", tint = Color(0xFFFCA5A5))
                        }
                    }
                }
            }
        }
    }
}
