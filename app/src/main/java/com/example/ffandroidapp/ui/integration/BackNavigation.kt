package com.example.ffandroidapp.ui.integration

/** Only screens with an explicit in-app return destination are mapped here. */
internal fun backDestination(stage: IntegrationStage): IntegrationStage? = when (stage) {
    IntegrationStage.Preparing -> IntegrationStage.ConfirmingUser
    IntegrationStage.ConfirmingUser -> IntegrationStage.Selecting
    IntegrationStage.Selecting -> IntegrationStage.Home
    else -> null
}
