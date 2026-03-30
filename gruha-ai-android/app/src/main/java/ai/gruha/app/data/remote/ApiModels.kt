package ai.gruha.app.data.remote

import com.squareup.moshi.Json

data class CreateProjectRequest(
    @Json(name = "type") val type: String,
    @Json(name = "title") val title: String? = null,
)

data class CreateProjectResponse(
    @Json(name = "project_id") val projectId: String? = null,
    @Json(name = "id") val id: String? = null,
)

data class PlanGenerateRequest(
    @Json(name = "project_id") val projectId: String,
    @Json(name = "plot_width_ft") val plotWidthFt: Double,
    @Json(name = "plot_depth_ft") val plotDepthFt: Double,
    @Json(name = "facing") val facing: String,
    @Json(name = "requirements") val requirements: String,
)

data class DesignGenerateRequest(
    @Json(name = "project_id") val projectId: String,
    @Json(name = "style") val style: String,
    @Json(name = "upload_id") val uploadId: String? = null,
)

data class JobIdResponse(
    @Json(name = "job_id") val jobId: String,
)

data class JobStatusResponse(
    @Json(name = "status") val status: String,
    @Json(name = "result_url") val resultUrl: String? = null,
    @Json(name = "progress") val progress: Int? = null,
)

data class UploadResponse(
    @Json(name = "upload_id") val uploadId: String? = null,
    @Json(name = "url") val url: String? = null,
)

data class ColorMatchRequest(
    @Json(name = "hex") val hex: String,
    @Json(name = "project_id") val projectId: String? = null,
)

data class ColorMatchResponse(
    @Json(name = "matches") val matches: List<PaintBrandMatch> = emptyList(),
)

data class PaintBrandMatch(
    @Json(name = "brand") val brand: String,
    @Json(name = "name") val name: String,
    @Json(name = "code") val code: String,
    @Json(name = "hex") val hex: String,
)
