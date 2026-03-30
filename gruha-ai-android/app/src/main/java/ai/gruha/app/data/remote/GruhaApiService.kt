package ai.gruha.app.data.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface GruhaApiService {
    @POST("project/create")
    suspend fun createProject(@Body body: CreateProjectRequest): Response<CreateProjectResponse>

    @POST("plan/generate")
    suspend fun generatePlan(@Body body: PlanGenerateRequest): Response<JobIdResponse>

    @Multipart
    @POST("design/upload")
    suspend fun uploadDesign(
        @Part image: MultipartBody.Part,
        @Part projectId: MultipartBody.Part?,
    ): Response<UploadResponse>

    @POST("design/generate")
    suspend fun generateDesign(@Body body: DesignGenerateRequest): Response<JobIdResponse>

    @GET("job/{id}")
    suspend fun getJob(@Path("id") id: String): Response<JobStatusResponse>

    @POST("color/match")
    suspend fun colorMatch(@Body body: ColorMatchRequest): Response<ColorMatchResponse>

    @GET("export/{projectId}")
    suspend fun exportPdf(@Path("projectId") projectId: String): Response<ResponseBody>
}
