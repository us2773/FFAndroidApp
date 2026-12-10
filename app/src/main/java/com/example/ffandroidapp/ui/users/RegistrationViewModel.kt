package com.example.ffandroidapp.ui.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ffandroidapp.api.UserApi
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.api.UserResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class RegistrationState(val busy: Boolean = false, val registered: UserIdentity? = null, val error: String? = null)

class RegistrationViewModel : ViewModel() {
    private val api = UserApi()
    var state by mutableStateOf(RegistrationState())
        private set

    fun register(name: String) {
        if (state.busy) return
        state = RegistrationState(busy = true)
        viewModelScope.launch {
            try {
                state = when (val result = api.register(name)) {
                    is UserResult.Success -> RegistrationState(registered = result.value)
                    UserResult.Duplicate -> RegistrationState(error = "同じ名前のユーザがいます")
                    UserResult.InvalidName -> RegistrationState(error = "名前は1〜100文字で入力してください")
                    is UserResult.Failure -> RegistrationState(error = result.message)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { state = RegistrationState(error = "ユーザ登録を確認できませんでした") }
        }
    }

    fun clear() { if (!state.busy) state = RegistrationState() }
}
