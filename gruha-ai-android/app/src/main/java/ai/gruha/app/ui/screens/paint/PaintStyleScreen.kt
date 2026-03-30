package ai.gruha.app.ui.screens.paint

import ai.gruha.app.GruhaApplication
import ai.gruha.app.data.ProjectRepository
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaintStyleScreen(
    projectId: String,
    repository: ProjectRepository,
    onBack: () -> Unit,
    onJobStarted: (projectId: String, jobId: String) -> Unit,
) {
    val app = LocalContext.current.applicationContext as GruhaApplication
    val scope = rememberCoroutineScope()
    val styles = listOf("Modern", "Traditional", "Minimal", "Coastal")
    var expanded by remember { mutableStateOf(false) }
    var style by remember { mutableStateOf(styles[0]) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var uploadProgress by remember { mutableStateOf(0f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Style") },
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
                    .padding(16.dp),
        ) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
            }
            Text("Choose a look for your room", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
            ) {
                OutlinedTextField(
                    value = style,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Style") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier =
                        Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                )
                androidx.compose.material3.ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    styles.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s) },
                            onClick = {
                                style = s
                                expanded = false
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            if (loading) {
                LinearProgressIndicator(
                    progress = { uploadProgress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text("Uploading…", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        uploadProgress = 0.1f
                        try {
                            val path = app.pendingPaintImagePath
                            if (path.isNullOrBlank()) {
                                error = "No photo. Go back and capture again."
                                return@launch
                            }
                            val file = File(path)
                            if (!file.exists()) {
                                error = "Photo file missing."
                                return@launch
                            }
                            uploadProgress = 0.35f
                            val up = repository.uploadDesignImage(projectId, file)
                            if (!up.success) {
                                error = up.message ?: "Upload failed"
                                return@launch
                            }
                            uploadProgress = 0.7f
                            val jobId =
                                repository.startDesignGeneration(
                                    projectId,
                                    style = style.lowercase(),
                                    uploadId = up.uploadId,
                                )
                            uploadProgress = 1f
                            onJobStarted(projectId, jobId)
                        } catch (e: Exception) {
                            error = e.message ?: "Something went wrong"
                        } finally {
                            loading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !loading,
            ) {
                Text("Upload and generate")
            }
        }
    }
}
