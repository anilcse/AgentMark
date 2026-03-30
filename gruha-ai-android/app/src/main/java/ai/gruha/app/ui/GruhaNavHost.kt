package ai.gruha.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ai.gruha.app.GruhaApplication
import ai.gruha.app.PendingJobStore
import ai.gruha.app.ui.navigation.Routes
import ai.gruha.app.ui.screens.home.HomeScreen
import ai.gruha.app.ui.screens.login.LoginScreen
import ai.gruha.app.ui.screens.paint.PaintCameraScreen
import ai.gruha.app.ui.screens.paint.PaintStyleScreen
import ai.gruha.app.ui.screens.plan.PlanFlowScreen
import ai.gruha.app.ui.screens.processing.ProcessingScreen
import ai.gruha.app.ui.screens.project.ProjectDetailScreen
import ai.gruha.app.ui.screens.projects.ProjectsListScreen

@Composable
fun GruhaNavHost() {
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as GruhaApplication
    val prefs = app.getSharedPreferences("gruha_prefs", android.content.Context.MODE_PRIVATE)
    val start =
        if (prefs.getString("jwt", null).isNullOrBlank()) {
            Routes.Login
        } else {
            Routes.Home
        }
    NavHost(navController = nav, startDestination = start) {
        composable(Routes.Login) {
            LoginScreen(
                onLoggedIn = {
                    nav.navigate(Routes.Home) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.Home) {
            HomeScreen(
                onCreatePlan = { nav.navigate(Routes.Plan) },
                onMyProjects = { nav.navigate(Routes.Projects) },
                onProjectCreatedForPaint = { id -> nav.navigate(Routes.paintCamera(id)) },
            )
        }
        composable(Routes.Projects) {
            ProjectsListScreen(
                onBack = { nav.popBackStack() },
                onOpenProject = { id -> nav.navigate(Routes.projectDetail(id)) },
            )
        }
        composable(Routes.Plan) {
            PlanFlowScreen(
                onBack = { nav.popBackStack() },
                onJobStarted = { projectId, jobId ->
                    PendingJobStore.set(projectId, jobId, "plan")
                    nav.navigate(Routes.Processing) {
                        popUpTo(Routes.Plan) { inclusive = true }
                    }
                },
            )
        }
        composable(
            Routes.PaintCamera,
            listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            PaintCameraScreen(
                projectId = projectId,
                onBack = { nav.popBackStack() },
                onCaptured = { nav.navigate(Routes.paintStyle(projectId)) },
            )
        }
        composable(
            Routes.PaintStyle,
            listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            PaintStyleScreen(
                projectId = projectId,
                repository = app.container.projectRepository,
                onBack = { nav.popBackStack() },
                onJobStarted = { pid, jobId ->
                    PendingJobStore.set(pid, jobId, "design")
                    nav.navigate(Routes.Processing)
                },
            )
        }
        composable(Routes.Processing) {
            val triple = remember { PendingJobStore.take() }
            if (triple == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
                return@composable
            }
            val (projectId, jobId, kind) = triple
            ProcessingScreen(
                projectId = projectId,
                jobId = jobId,
                kind = kind,
                onDone = {
                    nav.navigate(Routes.projectDetail(projectId)) {
                        popUpTo(Routes.Home) { inclusive = false }
                    }
                },
                onRetry = { nav.popBackStack() },
            )
        }
        composable(
            Routes.ProjectDetail,
            listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            ProjectDetailScreen(
                projectId = projectId,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
