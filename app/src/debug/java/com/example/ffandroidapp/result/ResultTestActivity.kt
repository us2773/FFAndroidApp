package com.example.ffandroidapp.result

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ffandroidapp.api.ApiClient
import com.example.ffandroidapp.api.ApiResult
import com.example.ffandroidapp.api.SampleAnalysisApi
import com.example.ffandroidapp.ui.result.ResultFeature
import com.example.ffandroidapp.ui.result.ResultPage
import com.example.ffandroidapp.ui.result.ResultMode
import com.example.ffandroidapp.ui.result.ResultScreen
import java.net.URLEncoder

private data class ComparisonFeature(val id: String, val reference: Double?, val target: Double?, val describe: String?)
private data class Comparison(val status: String, val features: List<ComparisonFeature>?, val error: ComparisonError?)
private data class ComparisonError(val message: String?)
private data class Comparisons(val previous: Comparison?, val baseline: Comparison?)

class ResultTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var pages by remember { mutableStateOf<List<ResultPage>?>(null) }
            var initialPage by remember { mutableStateOf<ResultPage?>(null) }
            var showInitial by remember { mutableStateOf(false) }
            var error by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                try {
                    when (val result = SampleAnalysisApi().analyze()) {
                        is ApiResult.Success -> {
                            val response = result.value
                            val measurement = response.measurement
                            val features = response.result?.features
                            if (response.status != "succeeded" || measurement == null || features == null) {
                                error = "サンプル測定の結果を取得できませんでした"
                            } else {
                                val first = ResultPage("初回記録", features.map { ResultFeature(it.id, null, null, it.value) }, initial = true)
                                initialPage = first
                                val userId = URLEncoder.encode(measurement.userId, Charsets.UTF_8.name())
                                val measurementId = URLEncoder.encode(measurement.measurementId, Charsets.UTF_8.name())
                                when (val comparison = ApiClient().get("/v2/users/$userId/measurements/$measurementId/comparisons", Comparisons::class.java)) {
                                    is ApiResult.Success -> {
                                        val value = comparison.value
                                        pages = buildList {
                                            add(value.previous?.toPage("前回とくらべて…", ResultMode.Previous) ?: first)
                                            value.baseline?.let { add(it.toPage("「元気な日」とくらべて…", ResultMode.Baseline)) }
                                        }
                                    }
                                    is ApiResult.HttpError -> error = "比較結果を取得できませんでした（HTTP ${comparison.statusCode}）"
                                    is ApiResult.NetworkError -> error = "比較結果の通信に失敗しました"
                                    is ApiResult.InvalidResponse -> error = "比較結果を読み取れませんでした"
                                }
                            }
                        }
                        is ApiResult.HttpError -> error = "サンプル測定を取得できませんでした（HTTP ${result.statusCode}）"
                        is ApiResult.NetworkError -> error = "サンプル測定の通信に失敗しました"
                        is ApiResult.InvalidResponse -> error = "サンプル測定を読み取れませんでした"
                    }
                } catch (_: IllegalArgumentException) {
                    error = "接続先の設定を確認してください"
                }
            }
            Column(Modifier.fillMaxSize()) {
                when {
                    error != null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(error!!, fontSize = 20.sp) }
                    pages == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("結果を取得中…", fontSize = 20.sp) }
                    else -> {
                        ResultScreen(if (showInitial) listOfNotNull(initialPage) else pages!!, Modifier.weight(1f))
                        OutlinedButton(onClick = { showInitial = !showInitial }, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                            Text(if (showInitial) "比較表示に戻る" else "初回記録を確認（模擬）")
                        }
                    }
                }
            }
        }
    }
}

private fun Comparison.toPage(title: String, mode: ResultMode): ResultPage = if (status != "succeeded" || features == null) {
    ResultPage(title, emptyList(), error = error?.message ?: "比較結果を表示できませんでした", mode = mode)
} else {
    ResultPage(title, features.map { ResultFeature(it.id, it.describe, it.reference, it.target) }, mode = mode)
}
