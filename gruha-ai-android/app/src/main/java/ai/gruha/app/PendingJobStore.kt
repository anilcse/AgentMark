package ai.gruha.app

object PendingJobStore {
    var projectId: String? = null
    var jobId: String? = null
    var kind: String? = null

    fun set(
        projectId: String,
        jobId: String,
        kind: String,
    ) {
        this.projectId = projectId
        this.jobId = jobId
        this.kind = kind
    }

    fun take(): Triple<String, String, String>? {
        val p = projectId ?: return null
        val j = jobId ?: return null
        val k = kind ?: return null
        projectId = null
        jobId = null
        kind = null
        return Triple(p, j, k)
    }
}
