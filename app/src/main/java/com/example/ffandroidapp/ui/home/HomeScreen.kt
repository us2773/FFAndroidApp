package com.example.ffandroidapp.ui.home

import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ffandroidapp.R
import com.example.ffandroidapp.ui.common.FaceMark

private val Ink = Color(0xFF102D3D)
private val Blue = Color(0xFF087BAF)
private val SelectedBackground = Color(0xFFE6F3F9)

private enum class HomeTab(val label: String, @DrawableRes val icon: Int) {
    History("履歴", R.drawable.ic_nav_history),
    Record("記録", R.drawable.ic_nav_record),
    Settings("設定", R.drawable.ic_nav_settings),
}

@Composable
fun HomeScreen(onStart: () -> Unit, modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(HomeTab.Record) }
    BackHandler(enabled = selected != HomeTab.Record) { selected = HomeTab.Record }
    Column(modifier.fillMaxSize().background(Color.White)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (selected == HomeTab.Record) {
                Text("今日の表情をチェック", Modifier.align(Alignment.TopCenter).padding(24.dp), color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                val interaction = remember { MutableInteractionSource() }
                val indication = LocalIndication.current
                Column(Modifier.align(Alignment.Center)
                    .semantics { contentDescription = "表情をチェック" }
                    .clickable(interactionSource = interaction, indication = indication, role = Role.Button, onClick = onStart)
                    .padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    FaceMark(Modifier.size(240.dp))
                    Spacer(Modifier.height(20.dp))
                    Text("タップして測定開始", color = Color.Black, fontSize = 20.sp)
                }
            }
        }
        HorizontalDivider(color = Color(0xFFD8E1E6))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(108.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            HomeTab.entries.forEach { tab ->
                val active = tab == selected
                val interaction = remember { MutableInteractionSource() }
                val indication = LocalIndication.current
                Column(Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = interaction, indication = indication, role = Role.Tab) { selected = tab },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(if (active) 62.dp else 48.dp).background(if (active) SelectedBackground else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(tab.icon), contentDescription = null, modifier = Modifier.size(if (active) 38.dp else 27.dp), tint = if (active) Blue else Ink)
                    }
                    Text(tab.label, color = if (active) Blue else Ink, fontSize = if (active) 19.sp else 17.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}
