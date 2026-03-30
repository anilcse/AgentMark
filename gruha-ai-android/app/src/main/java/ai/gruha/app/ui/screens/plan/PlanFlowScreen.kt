package ai.gruha.app.ui.screens.plan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ai.gruha.app.GruhaApplication
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanFlowScreen(
    onBack: () -> Unit,
    onJobStarted: (projectId: String, jobId: String) -> Unit,
) {
    val app = LocalContext.current.applicationContext as GruhaApplication
    val repo = app.container.projectRepository
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var width by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("") }
    var facingExpanded by remember { mutableStateOf(false) }
    val facings = listOf("North", "South", "East", "West")
    var facing by remember { mutableStateOf(facings[0]) }
    var requirements by remember { mutableStateOf("3 BHK, G+1") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create plan") },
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
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
            }
            when (step) {
                0 -> {
                    Text("Plot size (feet)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = width,
                        onValueChange = { width = it },
                        label = { Text("Width") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = depth,
                        onValueChange = { depth = it },
                        label = { Text("Depth") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val w = width.toDoubleOrNull()
                            val d = depth.toDoubleOrNull()
                            if (w == null || d == null || w <= 0 || d <= 0) {
                                error = "Enter valid width and depth."
                            } else {
                                error = null
                                step = 1
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Next")
                    }
                }
                1 -> {
                    Text("Facing", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    ExposedDropdownMenuBox(
                        expanded = facingExpanded,
                        onExpandedChange = { facingExpanded = !facingExpanded },
                    ) {
                        OutlinedTextField(
                            value = facing,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Direction") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = facingExpanded) },
                            modifier =
                                Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = facingExpanded,
                            onDismissRequest = { facingExpanded = false },
                        ) {
                            facings.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text(f) },
                                    onClick = {
                                        facing = f
                                        facingExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { step = 2 },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Next")
                    }
                }
                else -> {
                    Text("Requirements", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = requirements,
                        onValueChange = { requirements = it },
                        label = { Text("e.g. 3 BHK, G+1, car park") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                error = null
                                try {
                                    val p = repo.createProjectLocal("floor_plan", null)
                                    val w = width.toDoubleOrNull() ?: return@launch
                                    val d = depth.toDoubleOrNull() ?: return@launch
                                    val jobId =
                                        repo.generatePlan(
                                            projectId = p.id,
                                            widthFt = w,
                                            depthFt = d,
                                            facing = facing.lowercase(),
                                            requirements = requirements,
                                        )
                                    onJobStarted(p.id, jobId)
                                } catch (e: Exception) {
                                    error = e.message ?: "Could not start plan"
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !loading,
                    ) {
                        Text(if (loading) "Starting…" else "Generate plan")
                    }
                }
            }
        }
    }
}
