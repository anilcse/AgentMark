package ai.gruha.app.ui.screens.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ai.gruha.app.GruhaApplication
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsListScreen(
    onBack: () -> Unit,
    onOpenProject: (String) -> Unit,
) {
    val app = LocalContext.current.applicationContext as GruhaApplication
    val dao = app.database.gruhaDao()
    val projects by dao.observeProjects().collectAsState(initial = emptyList())
    val df = rememberDateFormat()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My projects") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
        ) {
            items(projects, key = { it.id }) { p ->
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { onOpenProject(p.id) },
                ) {
                    ListItem(
                        headlineContent = { Text(p.title ?: p.type) },
                        supportingContent = {
                            Text(
                                "${p.status} · ${df.format(Date(p.createdAtEpochMs))}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberDateFormat() =
    androidx.compose.runtime.remember {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    }
