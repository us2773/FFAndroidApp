package com.example.ffandroidapp.users

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ffandroidapp.api.UserApi
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.api.UserResult
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme
import kotlinx.coroutines.launch

data class UserTestState(val users: List<UserIdentity>? = null, val busy: Boolean = false, val message: String = "一覧を取得してください")

class UserTestViewModel : ViewModel() {
    private val api = UserApi()
    var state by mutableStateOf(UserTestState())
        private set

    fun refresh() {
        if (state.busy) return
        viewModelScope.launch {
            state = state.copy(busy = true, message = "取得中…")
            try {
                state = when (val result = api.list()) {
                    is UserResult.Success -> UserTestState(result.value, false, if (result.value.isEmpty()) "ユーザはまだいません" else "取得しました")
                    is UserResult.Failure -> state.copy(busy = false, message = result.message)
                    else -> state.copy(busy = false, message = "取得できませんでした")
                }
            } catch (_: IllegalArgumentException) { state = state.copy(busy = false, message = "接続先の設定を確認してください") }
        }
    }

    fun register(name: String) {
        if (state.busy) return
        viewModelScope.launch {
            state = state.copy(busy = true, message = "登録中…")
            try {
                when (val result = api.register(name)) {
                    is UserResult.Success -> {
                        val registered = result.value
                        state = when (val updated = api.list()) {
                            is UserResult.Success -> UserTestState(updated.value, false, "登録しました: ${registered.name}")
                            else -> state.copy(busy = false, message = "登録しました。一覧の更新に失敗しました")
                        }
                    }
                    UserResult.Duplicate -> state = state.copy(busy = false, message = "同じ名前のユーザがいます")
                    UserResult.InvalidName -> state = state.copy(busy = false, message = "名前は1〜100文字で入力してください")
                    is UserResult.Failure -> state = state.copy(busy = false, message = result.message)
                }
            } catch (_: IllegalArgumentException) { state = state.copy(busy = false, message = "接続先の設定を確認してください") }
        }
    }
}

class UserTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FFAndroidAppTheme { UserTestScreen() } }
    }
}

@Composable
private fun UserTestScreen(model: UserTestViewModel = viewModel()) {
    val state = model.state
    var dialog by androidx.compose.runtime.remember { mutableStateOf(false) }
    var name by androidx.compose.runtime.remember { mutableStateOf("") }
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ユーザ登録・取得テスト")
        Text(state.message)
        Button(enabled = !state.busy, onClick = model::refresh) { Text("一覧を取得") }
        Button(enabled = !state.busy, onClick = { name = ""; dialog = true }) { Text("ユーザを登録") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.users.orEmpty(), key = { it.userId }) { user -> Text("${user.name}  (${user.userId})") }
        }
    }
    if (dialog) AlertDialog(
        onDismissRequest = { dialog = false },
        title = { Text("ユーザを登録") },
        text = { OutlinedTextField(name, { name = it }, label = { Text("名前") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { dialog = false; model.register(name) }) { Text("登録") } },
        dismissButton = { TextButton(onClick = { dialog = false }) { Text("キャンセル") } },
    )
}
