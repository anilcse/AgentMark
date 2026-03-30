package ai.gruha.app.ui.navigation

object Routes {
    const val Login = "login"
    const val Home = "home"
    const val Projects = "projects"
    const val Plan = "plan"
    const val PaintCamera = "paint_camera/{projectId}"
    const val PaintStyle = "paint_style/{projectId}"
    const val Processing = "processing"
    const val ProjectDetail = "project/{projectId}"

    fun paintCamera(projectId: String) = "paint_camera/$projectId"
    fun paintStyle(projectId: String) = "paint_style/$projectId"
    fun projectDetail(projectId: String) = "project/$projectId"
}
