package com.example.ffandroidapp.integration

import com.example.ffandroidapp.ui.integration.IntegrationStage
import com.example.ffandroidapp.ui.integration.backDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackNavigationTest {
    @Test fun `preparation and selection return through the intended screens`() {
        assertEquals(IntegrationStage.ConfirmingUser, backDestination(IntegrationStage.Preparing))
        assertEquals(IntegrationStage.Home, backDestination(IntegrationStage.Selecting))
        assertEquals(IntegrationStage.Selecting, backDestination(IntegrationStage.ConfirmingUser))
    }

    @Test fun `recording and analyzing are not treated as simple back navigation`() {
        assertNull(backDestination(IntegrationStage.Recording))
        assertNull(backDestination(IntegrationStage.Analyzing))
    }
}
