package ai.gruha.app

import ai.gruha.app.data.JobPoller
import ai.gruha.app.data.ProjectRepository

class AppContainer(
    app: GruhaApplication,
) {
    private val db = app.database
    private val api = app.api
    val jobPoller = JobPoller(api)
    val projectRepository =
        ProjectRepository(
            context = app,
            dao = db.gruhaDao(),
            api = api,
            jobPoller = jobPoller,
        )
}
