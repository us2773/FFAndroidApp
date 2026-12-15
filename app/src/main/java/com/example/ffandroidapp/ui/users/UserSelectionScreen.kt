package com.example.ffandroidapp.ui.users

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.capture.FaceGuideIcon
import com.example.ffandroidapp.capture.FaceDisplay
import com.example.ffandroidapp.capture.UIState
import com.example.ffandroidapp.ui.common.BackButton
import com.example.ffandroidapp.users.UserSelectionState

private val Ink = Color(0xFF102D3D)
private val Blue = Color(0xFF087BAF)

@Composable
fun UserSelectionScreen(users: UserSelectionState, registration: RegistrationState, onSelect: (UserIdentity) -> Unit,
    onRefresh: () -> Unit, onRegister: (String) -> Unit, onDismissRegistration: () -> Unit, onBack: () -> Unit) {
    var dialog by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    SelectionLayout(onBack = onBack) {
        Column(Modifier.weight(1f).fillMaxWidth().border(1.5.dp, Ink, RoundedCornerShape(24.dp)).padding(20.dp)) {
            Text("名前を教えてね！", modifier = Modifier.fillMaxWidth(), color = Ink, fontSize = 26.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            when {
                users.loading -> Text("ユーザを取得中…", color = Ink, fontSize = 20.sp)
                users.error != null -> Text(users.error, color = Ink, fontSize = 20.sp)
                !users.loaded -> Text("ユーザ一覧を準備中…", color = Ink, fontSize = 20.sp)
                users.users.isEmpty() -> Text("ユーザはまだいません", color = Ink, fontSize = 20.sp)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(users.users, key = { it.userId }) { user ->
                    val interaction = remember { MutableInteractionSource() }
                    val indication = LocalIndication.current
                    Box(Modifier.fillMaxWidth().border(1.dp, Color(0xFFD5E0E5), RoundedCornerShape(12.dp))
                        .clickable(interactionSource = interaction, indication = indication, enabled = !users.loading && !registration.busy) { onSelect(user) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(user.name, color = Ink, fontSize = 22.sp)
                    }
                }
            }
            TextButton(onClick = onRefresh, enabled = !users.loading && !registration.busy, modifier = Modifier.align(Alignment.End)) { Text("一覧を更新", fontSize = 18.sp) }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = { name = ""; onDismissRegistration(); dialog = true }, enabled = !registration.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) { Text("チェックは初めて？", fontSize = 21.sp) }
    }
    if (dialog && registration.registered == null) {
        AlertDialog(onDismissRequest = { if (!registration.busy) { dialog = false; onDismissRegistration() } },
            containerColor = Color.White,
            title = { Text("名前を教えてね", color = Ink, fontSize = 24.sp) },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名前") }, singleLine = true,
                        enabled = !registration.busy, modifier = Modifier.fillMaxWidth())
                    registration.error?.let { Text(it, color = Color(0xFFAA2525), fontSize = 18.sp) }
                }
            },
            confirmButton = { TextButton(onClick = { onRegister(name) }, enabled = !registration.busy) { Text(if (registration.busy) "登録中…" else "登録", fontSize = 18.sp) } },
            dismissButton = { TextButton(onClick = { dialog = false; onDismissRegistration() }, enabled = !registration.busy) { Text("キャンセル", fontSize = 18.sp) } })
    }
}

@Composable
fun UserConfirmationScreen(userName: String, onConfirm: () -> Unit, onBack: () -> Unit) {
    SelectionLayout(onBack = onBack) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().border(1.5.dp, Ink, RoundedCornerShape(24.dp)).padding(28.dp), contentAlignment = Alignment.Center) {
            Text("${userName}さんだね！\nそれではチェックを\nはじめるよ", textAlign = TextAlign.Center,
                color = Ink, fontSize = 26.sp, lineHeight = 38.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = Blue),
            modifier = Modifier.align(Alignment.End).heightIn(min = 56.dp)) { Text("OK", fontSize = 22.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun SelectionLayout(onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
    val bottomPadding = if (onBack != null && maxWidth < 600.dp) 96.dp else 24.dp
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = bottomPadding)) {
        Text("ユーザ選択", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth >= 600.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    FaceGuideIcon(UIState(display = FaceDisplay.FACE), Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1.4f).fillMaxHeight(), content = content)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    FaceGuideIcon(UIState(display = FaceDisplay.FACE), Modifier.fillMaxWidth().height(200.dp))
                    Spacer(Modifier.height(16.dp))
                    Column(Modifier.weight(1f).fillMaxWidth(), content = content)
                }
            }
        }
    }
    if (onBack != null) {
        BackButton(onClick = onBack, modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 24.dp))
    }
    }
}
