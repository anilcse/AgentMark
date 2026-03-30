package ai.gruha.app.data

import android.content.Context
import ai.gruha.app.data.local.DesignEntity
import ai.gruha.app.data.local.GruhaDao
import ai.gruha.app.data.local.ProjectEntity
import ai.gruha.app.data.remote.ColorMatchRequest
import ai.gruha.app.data.remote.CreateProjectRequest
import ai.gruha.app.data.remote.DesignGenerateRequest
import ai.gruha.app.data.remote.GruhaApiService
import ai.gruha.app.data.remote.PaintBrandMatch
import ai.gruha.app.data.remote.PlanGenerateRequest
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ProjectRepository(
    private val context: Context,
    private val dao: GruhaDao,
    private val api: GruhaApiService,
    private val jobPoller: JobPoller,
) {
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()

    fun observeProject(id: String): Flow<ProjectEntity?> = dao.observeProject(id)

    fun observeDesign(projectId: String): Flow<DesignEntity?> = dao.observeDesign(projectId)

    suspend fun createProjectLocal(
        type: String,
        title: String?,
    ): ProjectEntity {
        val id = UUID.randomUUID().toString()
        val entity =
            ProjectEntity(
                id = id,
                type = type,
                createdAtEpochMs = System.currentTimeMillis(),
                status = "draft",
                title = title,
            )
        dao.upsertProject(entity)
        try {
            val remote = api.createProject(CreateProjectRequest(type = type, title = title))
            if (remote.isSuccessful) {
                val pid = remote.body()?.projectId ?: remote.body()?.id
                if (!pid.isNullOrBlank()) {
                    dao.upsertProject(entity.copy(remoteId = pid, status = "synced"))
                }
            }
        } catch (_: Exception) {
            // offline: keep local
        }
        return dao.getProject(id)!!
    }

    suspend fun updateProjectStatus(
        id: String,
        status: String,
    ) {
        val p = dao.getProject(id) ?: return
        dao.upsertProject(p.copy(status = status))
    }

    suspend fun generatePlan(
        projectId: String,
        widthFt: Double,
        depthFt: Double,
        facing: String,
        requirements: String,
    ): String {
        val p = dao.getProject(projectId) ?: error("Unknown project")
        val remoteId = p.remoteId ?: projectId
        val resp =
            api.generatePlan(
                PlanGenerateRequest(
                    projectId = remoteId,
                    plotWidthFt = widthFt,
                    plotDepthFt = depthFt,
                    facing = facing,
                    requirements = requirements,
                ),
            )
        if (!resp.isSuccessful) error("Plan request failed: ${resp.code()}")
        val jobId = resp.body()?.jobId ?: error("No job_id")
        dao.upsertProject(p.copy(status = "processing"))
        return jobId
    }

    suspend fun uploadDesignImage(
        projectId: String,
        file: File,
    ): UploadResult {
        val p = dao.getProject(projectId) ?: error("Unknown project")
        val remoteId = p.remoteId ?: projectId
        val body = file.asRequestBody("image/jpeg".toMediaType())
        val part =
            MultipartBody.Part.createFormData(
                "image",
                file.name,
                body,
            )
        val projectPart =
            MultipartBody.Part.createFormData("project_id", remoteId)
        val resp = api.uploadDesign(part, projectPart)
        if (!resp.isSuccessful) {
            return UploadResult(success = false, message = "Upload failed (${resp.code()})")
        }
        val uploadId = resp.body()?.uploadId
        val url = resp.body()?.url
        return UploadResult(success = true, uploadId = uploadId, imageUrl = url)
    }

    suspend fun startDesignGeneration(
        projectId: String,
        style: String,
        uploadId: String?,
    ): String {
        val p = dao.getProject(projectId) ?: error("Unknown project")
        val remoteId = p.remoteId ?: projectId
        val resp =
            api.generateDesign(
                DesignGenerateRequest(
                    projectId = remoteId,
                    style = style,
                    uploadId = uploadId,
                ),
            )
        if (!resp.isSuccessful) error("Design generate failed: ${resp.code()}")
        val jobId = resp.body()?.jobId ?: error("No job_id")
        dao.upsertProject(p.copy(status = "processing"))
        return jobId
    }

    suspend fun pollPlanJob(
        projectId: String,
        jobId: String,
        onProgress: ((Int?) -> Unit)? = null,
    ): Boolean {
        val result =
            jobPoller.pollJob(jobId) { status ->
                onProgress?.invoke(status.progress)
            }
        val p = dao.getProject(projectId) ?: return false
        when (result.status.lowercase()) {
            "completed", "complete", "done", "success" -> {
                dao.upsertProject(p.copy(status = "completed"))
                return true
            }
            else -> {
                dao.upsertProject(p.copy(status = "failed"))
                return false
            }
        }
    }

    suspend fun pollAndPersistDesign(
        projectId: String,
        jobId: String,
        onProgress: ((Int?) -> Unit)? = null,
    ): Boolean {
        val result =
            jobPoller.pollJob(jobId) { status ->
                onProgress?.invoke(status.progress)
            }
        val p = dao.getProject(projectId) ?: return false
        when (result.status.lowercase()) {
            "completed", "complete", "done", "success" -> {
                val urls =
                    result.resultUrl?.let { listOf(it) } ?: emptyList()
                val designId = "${projectId}_design"
                dao.upsertDesign(
                    DesignEntity(
                        id = designId,
                        projectId = projectId,
                        imageUrlsJson = DesignJson.imageUrlsToJson(urls),
                        colorPaletteJson = "[]",
                        synced = true,
                        resultJobId = jobId,
                    ),
                )
                dao.upsertProject(p.copy(status = "completed"))
                return true
            }
            else -> {
                dao.upsertProject(p.copy(status = "failed"))
                return false
            }
        }
    }

    suspend fun matchColor(
        hex: String,
        projectId: String?,
    ): List<PaintBrandMatch> {
        val resp =
            api.colorMatch(
                ColorMatchRequest(hex = hex, projectId = projectId),
            )
        if (!resp.isSuccessful) return emptyList()
        return resp.body()?.matches ?: emptyList()
    }

    suspend fun downloadPdf(projectId: String): File? {
        val p = dao.getProject(projectId) ?: return null
        val remoteId = p.remoteId ?: projectId
        return try {
            val resp = api.exportPdf(remoteId)
            if (!resp.isSuccessful) return null
            val body = resp.body() ?: return null
            val out = File(context.cacheDir, "gruha_export_${projectId}.pdf")
            FileOutputStream(out).use { fos -> body.byteStream().use { it.copyTo(fos) } }
            out
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePalette(
        projectId: String,
        entries: List<ColorPaletteEntry>,
    ) {
        val existing = dao.getDesignForProject(projectId)
        val designId = existing?.id ?: "${projectId}_design"
        dao.upsertDesign(
            DesignEntity(
                id = designId,
                projectId = projectId,
                imageUrlsJson = existing?.imageUrlsJson ?: "[]",
                colorPaletteJson = DesignJson.paletteToJson(entries),
                synced = existing?.synced ?: false,
                resultJobId = existing?.resultJobId,
            ),
        )
    }

    data class UploadResult(
        val success: Boolean,
        val uploadId: String? = null,
        val imageUrl: String? = null,
        val message: String? = null,
    )
}
