package com.example.ffandroidapp.ui.result

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ffandroidapp.ui.common.FaceHighlight
import com.example.ffandroidapp.ui.common.FaceMark
import java.util.Locale

data class ResultFeature(val id: String, val description: String?, val reference: Double?, val value: Double?)
data class ResultPage(val title: String, val features: List<ResultFeature>, val initial: Boolean = false, val error: String? = null)

fun featureHighlight(id: String): FaceHighlight = when (id.substringBefore('_').uppercase(Locale.ROOT)) {
    "AU05", "AU45" -> FaceHighlight.Eyes
    "AU14", "AU15", "AU17", "AU26" -> FaceHighlight.Mouth
    else -> FaceHighlight.None
}

/** ID-to-heading can later be replaced without changing the card layout. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ResultScreen(pages: List<ResultPage>, modifier: Modifier = Modifier, initialHeading: (String) -> String = { it }) {
    if (pages.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("表示できる結果がありません", fontSize = 22.sp) }
        return
    }
    val pager = rememberPagerState(pageCount = { pages.size })
    Column(modifier.fillMaxSize().background(Color.White).padding(24.dp)) {
        Text("結果", color = Color(0xFF102D3D), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        if (pages.size > 1) Text("左右にスワイプして比較を切り替え", color = Color(0xFF102D3D), fontSize = 18.sp)
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), key = { it }) { index ->
            ResultPageContent(pages[index], initialHeading)
        }
    }
}

@Composable
private fun ResultPageContent(page: ResultPage, initialHeading: (String) -> String) {
    val list = rememberLazyListState()
    val highlight by remember(page.features, list) { derivedStateOf {
        page.features.getOrNull(list.layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0)?.id?.let(::featureHighlight) ?: FaceHighlight.None
    } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(page.title, modifier = Modifier.fillMaxWidth(), color = Color(0xFF102D3D), fontSize = 22.sp)
                    FaceMark(Modifier.weight(1f).fillMaxWidth(), highlight)
                }
                ResultCards(page, initialHeading, list, Modifier.weight(1.4f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Text(page.title, color = Color(0xFF102D3D), fontSize = 22.sp)
                FaceMark(Modifier.fillMaxWidth().height(150.dp), highlight)
                ResultCards(page, initialHeading, list, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResultCards(page: ResultPage, initialHeading: (String) -> String, list: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier = Modifier) {
    if (page.error != null) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(page.error, fontSize = 20.sp) }
        return
    }
    LazyColumn(modifier.fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
        itemsIndexed(page.features, key = { index, item -> "${item.id}:$index" }) { _, item ->
            Column(Modifier.fillMaxWidth().border(1.5.dp, Color(0xFF102D3D), RoundedCornerShape(20.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (page.initial) initialHeading(item.id) else item.description?.takeIf { it.isNotBlank() } ?: item.id, color = Color(0xFF102D3D), fontSize = 22.sp, lineHeight = 32.sp)
                Text("スコア", color = Color(0xFF102D3D), fontSize = 18.sp)
                Text("${formatScore(item.reference)}   →   ${formatScore(item.value)}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Color(0xFF102D3D), fontSize = 26.sp)
            }
        }
        if (page.initial) item { Text("これからの記録と比べることで、変化を振り返ることができます。", color = Color(0xFF102D3D), fontSize = 20.sp, lineHeight = 30.sp) }
        if (page.features.isEmpty()) item { Text("表示できる特徴量がありません", fontSize = 20.sp) }
    }
}

private fun formatScore(value: Double?): String = value?.takeIf { it.isFinite() }?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "---"
