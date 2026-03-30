package ai.gruha.app.data

import ai.gruha.app.data.remote.GruhaApiService
import ai.gruha.app.data.remote.JobStatusResponse
import kotlinx.coroutines.delay

class JobPoller(
    private val api: GruhaApiService,
) {
    suspend fun pollJob(
        jobId: String,
        intervalSeconds: Long = 4L,
        maxAttempts: Int = 120,
        onProgress: (JobStatusResponse) -> Unit = {},
    ): JobStatusResponse {
        val intervalMs = intervalSeconds * 1000L
        repeat(maxAttempts) {
            val resp = api.getJob(jobId)
            if (!resp.isSuccessful) {
                delay(intervalMs)
                return@repeat
            }
            val body = resp.body() ?: run {
                delay(intervalMs)
                return@repeat
            }
            onProgress(body)
            when (body.status.lowercase()) {
                "completed", "complete", "done", "success" -> return body
                "failed", "error" -> return body
                else -> delay(intervalMs)
            }
        }
        return JobStatusResponse(status = "failed", resultUrl = null, progress = null)
    }
}
