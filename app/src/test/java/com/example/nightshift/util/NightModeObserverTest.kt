package com.example.nightshift.util

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.nightshift.data.DimmerConfig
import com.example.nightshift.data.DimmerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class NightModeObserverTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun updateNightModeState_updatesFlowAndRepoCombinedConfig() = runTest {
        val testFile = tmpFolder.newFile("test_night_mode_preferences.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )

        val initialConfig = DimmerConfig(
            intensity = 0.4f,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.5f
        )

        val dummyContext = object : android.content.ContextWrapper(null) {}
        val observer = NightModeObserver(context = dummyContext)

        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = observer,
            externalScope = backgroundScope
        )

        repository.updateConfig(initialConfig)

        observer.updateNightModeState(false)
        val configLight = repository.configFlow.first()
        assertFalse(configLight.isSystemNightModeActive)
        assertEquals(0.4f, configLight.effectiveIntensity, 0.001f)
        assertFalse(configLight.isOverlayActive)

        observer.updateNightModeState(true)
        val configDark = repository.configFlow.first()
        assertTrue(configDark.isSystemNightModeActive)
        assertEquals(0.6f, configDark.effectiveIntensity, 0.001f)
        assertTrue(configDark.isOverlayActive)
    }
}
