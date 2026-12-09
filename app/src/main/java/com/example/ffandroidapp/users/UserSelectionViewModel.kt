package com.example.ffandroidapp.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ffandroidapp.api.UserApi
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.api.UserResult
import kotlinx.coroutines.launch

data class UserSelectionState(
    val users: List<UserIdentity> = emptyList(),
    val selected: UserIdentity? = null,
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
) {
    fun withUsers(updated: List<UserIdentity>): UserSelectionState =
        UserSelectionState(users = updated, selected = updated.firstOrNull { it.userId == selected?.userId }, loaded = true)

    fun selecting(userId: String): UserSelectionState =
        if (!loading && error == null && loaded) copy(selected = users.firstOrNull { it.userId == userId }) else this
}

/** Selection is scoped to the owning screen's ViewModel and is not persisted. */
class UserSelectionViewModel : ViewModel() {
    private val api = UserApi()
    var state by mutableStateOf(UserSelectionState())
        private set

    init { refresh() }

    fun refresh() {
        if (state.loading) return
        viewModelScope.launch {
            state = state.copy(loading = true, error = null)
            try {
                state = when (val result = api.list()) {
                    is UserResult.Success -> state.withUsers(result.value)
                    is UserResult.Failure -> UserSelectionState(error = result.message)
                    else -> UserSelectionState(error = "ユーザ一覧を取得できませんでした")
                }
            } catch (_: IllegalArgumentException) {
                state = UserSelectionState(error = "接続先の設定を確認してください")
            }
        }
    }

    fun select(userId: String) {
        state = state.selecting(userId)
    }
}
