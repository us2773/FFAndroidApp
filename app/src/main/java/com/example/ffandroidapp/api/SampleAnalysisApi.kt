package com.example.ffandroidapp.api

import com.google.gson.annotations.SerializedName

class SampleAnalysisApi(private val client: ApiClient = ApiClient()) {
    suspend fun analyze(delaySeconds: Int = 0): ApiResult<AnalysisResponse> {
        require(delaySeconds in 0..300) { "delaySeconds must be between 0 and 300" }
        return client.post(
            path = "/v2/sample-analyses?delay_seconds=$delaySeconds",
            responseType = AnalysisResponse::class.java,
            readTimeoutMillis = (delaySeconds + 30) * 1_000,
        )
    }
}

data class AnalysisResponse(
    @SerializedName("schema_version") val schemaVersion: String,
    @SerializedName("analysis_id") val analysisId: String,
    val status: String,
    val result: AnalysisResult?,
    val error: AnalysisError?,
    val metadata: AnalysisMetadata,
    val measurement: MeasurementReference?,
)

data class AnalysisResult(val features: List<AnalysisFeature>, val summary: AnalysisSummary)
data class AnalysisFeature(val id: String, val label: String, val value: Double?, val describe: String?, val error: AnalysisError?)
data class AnalysisSummary(val message: String?, val advise: String?)
data class AnalysisError(val code: String, val message: String, val stage: String?, val detail: String?)
data class AnalysisMetadata(
    val pipeline: String?,
    @SerializedName("analysis_version") val analysisVersion: String?,
    @SerializedName("parameter_set_id") val parameterSetId: String?,
)
data class MeasurementReference(
    @SerializedName("measurement_id") val measurementId: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("captured_at") val capturedAt: String,
)
