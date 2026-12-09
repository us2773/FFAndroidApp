package com.example.ffandroidapp.users

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme

class UserSelectionTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FFAndroidAppTheme { UserSelectionScreen() } }
    }
}

@Composable
private fun UserSelectionScreen(model: UserSelectionViewModel = viewModel()) {
    val state = model.state
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ユーザ選択テスト")
        Text(when {
            state.loading -> "取得中…"
            state.error != null -> state.error
            !state.loaded -> "未取得"
            state.users.isEmpty() -> "ユーザはまだいません"
            state.selected == null -> "ユーザを選択してください"
            else -> "選択中: ${state.selected.name}"
        })
        state.selected?.let { Text("ユーザID: ${it.userId}") }
        Button(enabled = !state.loading, onClick = model::refresh) { Text("一覧を更新") }
        LazyColumn {
            items(state.users, key = { it.userId }) { user ->
                val interactionSource = remember { MutableInteractionSource() }
                val indication = LocalIndication.current
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth().clickable(
                        interactionSource = interactionSource,
                        indication = indication,
                        enabled = !state.loading,
                    ) { model.select(user.userId) },
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    RadioButton(selected = state.selected?.userId == user.userId, onClick = { model.select(user.userId) }, enabled = !state.loading)
                    Text(user.name)
                }
            }
        }
    }
}
