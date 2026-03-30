package ai.gruha.app.ui.screens.processing

import ai.gruha.app.GruhaApplication
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val tips =
    listOf(
        "Tip: Natural light gives truer colors.",
        "Tip: Note the brand code before you buy paint.",
        "Tip: One wall at a time keeps the room usable.",
    )

@Composable
fun ProcessingScreen(
    projectId: String,
    jobId: String,
    kind: String,
    onDone: () -> Unit,
    onRetry: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as GruhaApplication
    val repo = app.container.projectRepository
    var status by remember { mutableStateOf("Starting…") }
    var progress by remember { mutableStateOf<Int?>(null) }
    var failed by remember { mutableStateOf(false) }
    var tipIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(jobId, kind) {
        val tipJob =
            launch {
                while (isActive) {
                    delay(5000)
                    tipIndex = (tipIndex + 1) % tips.size
                }
            }
        try {
            val onProg: (Int?) -> Unit = { p -> if (p != null) progress = p }
            val ok =
                if (kind == "design") {
                    repo.pollAndPersistDesign(projectId, jobId, onProgress = onProg)
                } else {
                    repo.pollPlanJob(projectId, jobId, onProgress = onProg)
                }
            if (ok) {
                status = "Done"
                onDone()
            } else {
                status = "Could not finish. Check connection and try again."
                failed = true
            }
        } catch (e: Exception) {
            status = e.message ?: "Error"
            failed = true
        } finally {
            tipJob.cancel()
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (kind == "design") {
                "Creating your design"
            } else {
                "Generating your plan"
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(16.dp))
        if (progress != null) {
            LinearProgressIndicator(
                progress = { (progress ?: 0).coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${progress}%", style = MaterialTheme.typography.labelLarge)
        } else {
            CircularProgressIndicator()
        }
        Spacer(Modifier.height(24.dp))
        Text(status, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Text(
            tips[tipIndex],
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (failed) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}
