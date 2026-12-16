package com.example.ffandroidapp.ui.integration

import com.example.ffandroidapp.api.AnalysisResponse
import com.example.ffandroidapp.api.ApiClient
import com.example.ffandroidapp.api.ApiResult
import com.example.ffandroidapp.ui.result.ResultFeature
import com.example.ffandroidapp.ui.result.ResultMode
import com.example.ffandroidapp.ui.result.ResultPage
import com.google.gson.JsonObject
import java.net.URLEncoder

internal data class MappedResults(val pages: List<ResultPage>, val failedComparisons: List<String>)

internal suspend fun loadResultPages(api: ApiClient, analysis: AnalysisResponse): ApiResult<MappedResults> {
    val reference = analysis.measurement ?: return ApiResult.InvalidResponse(IllegalArgumentException("Missing measurement"))
    val userId = URLEncoder.encode(reference.userId, Charsets.UTF_8.name())
    val measurementId = URLEncoder.encode(reference.measurementId, Charsets.UTF_8.name())
    return when (val response = api.get("/v2/users/$userId/measurements/$measurementId/comparisons", JsonObject::class.java)) {
        is ApiResult.Success -> try { ApiResult.Success(mapResults(analysis, response.value), response.statusCode) }
            catch (e: RuntimeException) { ApiResult.InvalidResponse(e) }
        is ApiResult.HttpError -> response
        is ApiResult.NetworkError -> response
        is ApiResult.InvalidResponse -> response
    }
}

/** Adapt the existing comparison API response to the result UI, without changing the API contract. */
internal fun mapResults(analysis: AnalysisResponse, comparisons: JsonObject): MappedResults {
    val features = requireNotNull(analysis.result?.features) { "Missing measurement features" }
    val measurementId = requireNotNull(analysis.measurement?.measurementId) { "Missing measurement ID" }
    require(comparisons.get("measurement_id")?.takeUnless { it.isJsonNull }?.asString == measurementId) {
        "Comparison measurement ID does not match"
    }
    val initial = ResultPage("初回記録", features.map { ResultFeature(it.id, null, null, it.value) }, initial = true)
    val failures = mutableListOf<String>()
    fun comparison(key: String, title: String, mode: ResultMode): ResultPage? {
        val raw = comparisons.get(key) ?: throw IllegalArgumentException("Missing comparison field: $key")
        if (raw.isJsonNull) return null
        val value = raw.asJsonObject
        val status = value.get("status")?.asString ?: throw IllegalArgumentException("Missing comparison status: $key")
        if (status == "failed") {
            failures.add(key)
            val error = value.getAsJsonObject("error")?.get("message")?.takeUnless { it.isJsonNull }?.asString
            return ResultPage(title, emptyList(), error = error ?: "比較結果を表示できませんでした", mode = mode)
        }
        require(status == "succeeded") { "Unknown comparison status: $key" }
        val items = value.getAsJsonArray("features") ?: throw IllegalArgumentException("Missing comparison features: $key")
        return ResultPage(title, items.map { element ->
            val feature = element.asJsonObject
            fun number(field: String): Double? = feature.get(field)?.takeUnless { it.isJsonNull }?.asDouble
            val id = feature.get("id")?.asString?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("Missing feature ID")
            val description = feature.get("describe")?.takeUnless { it.isJsonNull }?.asString
            ResultFeature(id, description, number("reference"), number("target"))
        }, mode = mode)
    }
    val previous = comparison("previous", "前回とくらべて…", ResultMode.Previous)
    val baseline = comparison("baseline", "「元気な日」とくらべて…", ResultMode.Baseline)
    return MappedResults(buildList { add(previous ?: initial); baseline?.let(::add) }, failures)
}
