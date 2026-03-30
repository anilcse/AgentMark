package ai.gruha.app.ui.screens.project

import ai.gruha.app.GruhaApplication
import ai.gruha.app.data.ColorPaletteEntry
import ai.gruha.app.data.DesignJson
import ai.gruha.app.data.remote.PaintBrandMatch
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: String,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as GruhaApplication
    val repo = app.container.projectRepository
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val project by repo.observeProject(projectId).collectAsState(initial = null)
    val design by repo.observeDesign(projectId).collectAsState(initial = null)
    var hexInput by remember { mutableStateOf("#F2E8DC") }
    var matching by remember { mutableStateOf(false) }

    val urls =
        remember(design?.imageUrlsJson) {
            design?.imageUrlsJson?.let { DesignJson.imageUrlsFromJson(it) } ?: emptyList()
        }
    val palette =
        remember(design?.colorPaletteJson) {
            design?.colorPaletteJson?.let { DesignJson.paletteFromJson(it) } ?: emptyList()
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project?.title ?: project?.type ?: "Project") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
        ) {
            Text("Images", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (urls.isEmpty()) {
                Text("No images yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(urls) { url ->
                        Card {
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier =
                                    Modifier
                                        .width(160.dp)
                                        .height(120.dp),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Color codes", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (palette.isEmpty()) {
                Text(
                    "Match a color to Asian Paints, Berger, and Nippon (top 3 each).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        label = { Text("HEX") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                matching = true
                                try {
                                    val hex = hexInput.trim().ifBlank { "#F2E8DC" }
                                    val matches = repo.matchColor(hex, project?.remoteId ?: projectId)
                                    val topPerBrand =
                                        matches
                                            .groupBy { it.brand }
                                            .values
                                            .flatMap { list -> list.take(3) }
                                    val entry =
                                        ColorPaletteEntry(
                                            displayName = "Matched",
                                            hex = hex,
                                            matches = topPerBrand,
                                        )
                                    repo.savePalette(projectId, listOf(entry))
                                    Toast.makeText(ctx, "Matches saved", Toast.LENGTH_SHORT).show()
                                } finally {
                                    matching = false
                                }
                            }
                        },
                        enabled = !matching,
                    ) {
                        Text("Match")
                    }
                }
            }
            palette.forEach { entry ->
                ColorBlock(
                    name = entry.displayName,
                    hex = entry.hex,
                    matches = entry.matches,
                    onCopy = { text -> copyToClipboard(ctx, text) },
                )
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val file = repo.downloadPdf(projectId)
                        if (file == null || !file.exists()) {
                            Toast.makeText(ctx, "PDF not available (offline or API error)", Toast.LENGTH_LONG).show()
                            return@launch
                        }
                        val uri =
                            FileProvider.getUriForFile(
                                ctx,
                                "${ctx.packageName}.fileprovider",
                                file,
                            )
                        val intent =
                            Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        ctx.startActivity(Intent.createChooser(intent, "Open PDF"))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Download PDF")
            }
        }
    }
}

@Composable
private fun ColorBlock(
    name: String,
    hex: String,
    matches: List<PaintBrandMatch>,
    onCopy: (String) -> Unit,
) {
    val color =
        runCatching {
            Color(android.graphics.Color.parseColor(hex.trim()))
        }.getOrElse { MaterialTheme.colorScheme.surfaceVariant }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text(hex, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            matches.take(9).forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.bodyLarge)
                        Text("${m.brand} — ${m.code}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { onCopy(m.code) }) {
                        Text("Copy")
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private fun copyToClipboard(
    context: Context,
    text: String,
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("paint_code", text))
    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}
