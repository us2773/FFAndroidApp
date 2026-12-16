package com.example.ffandroidapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.example.ffandroidapp.measurement.MeasurementViewModel
import com.example.ffandroidapp.ui.integration.IntegrationCoordinator
import com.example.ffandroidapp.ui.integration.IntegrationScreen
import com.example.ffandroidapp.ui.integration.IntegrationSession
import com.example.ffandroidapp.users.UserSelectionViewModel
import com.example.ffandroidapp.ui.users.RegistrationViewModel

class MainActivity : ComponentActivity() {
    private lateinit var coordinator: IntegrationCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val users = ViewModelProvider(this)[UserSelectionViewModel::class.java]
        val measurement = ViewModelProvider(this)[MeasurementViewModel::class.java]
        val session = ViewModelProvider(this)[IntegrationSession::class.java]
        val registration = ViewModelProvider(this)[RegistrationViewModel::class.java]
        coordinator = IntegrationCoordinator(this, users, measurement, session)
        setContent { IntegrationScreen(coordinator, registration) }
    }

    override fun onStop() {
        super.onStop()
        coordinator.onStop()
    }

}
