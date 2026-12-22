package com.example.nightshift.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
class DimmerRepositoryTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun defaultValues_areCorrect() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_1.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        val config = repository.configFlow.first()
        assertEquals(0.3f, config.intensity, 0.001f)
        assertEquals(0, config.red)
        assertEquals(0, config.green)
        assertEquals(0, config.blue)
        assertFalse(config.isEnabled)
        assertFalse(config.isServiceEnabled)
        assertFalse(config.isAutoNightModeEnabled)
        assertEquals(1.25f, config.nightModeMultiplier, 0.001f)
    }

    @Test
    fun updateIntensity_persistsAndEmitsNewValue() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_2.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        repository.updateIntensity(0.65f)
        val config = repository.configFlow.first()
        assertEquals(0.65f, config.intensity, 0.001f)
    }

    @Test
    fun updateRgb_persistsAndEmitsNewValues() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_3.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        repository.updateRgb(red = 200, green = 150, blue = 50)
        val config = repository.configFlow.first()
        assertEquals(200, config.red)
        assertEquals(150, config.green)
        assertEquals(50, config.blue)
    }

    @Test
    fun setEnabled_persistsAndEmitsNewValue() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_4.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        repository.setEnabled(true)
        val config = repository.configFlow.first()
        assertTrue(config.isEnabled)
        assertTrue(config.isServiceEnabled)

        repository.setEnabled(false)
        val config2 = repository.configFlow.first()
        assertFalse(config2.isEnabled)
    }

    @Test
    fun setAutoNightModeEnabled_persistsAndEmitsNewValue() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_5.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        repository.setAutoNightModeEnabled(true)
        val config = repository.configFlow.first()
        assertTrue(config.isAutoNightModeEnabled)
    }

    @Test
    fun updateNightModeMultiplier_persistsAndEmitsNewValue() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_6.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        repository.updateNightModeMultiplier(1.6f)
        val config = repository.configFlow.first()
        assertEquals(1.6f, config.nightModeMultiplier, 0.001f)
    }

    @Test
    fun updateConfig_persistsAllFields() = runTest {
        val testFile = tmpFolder.newFile("test_dimmer_preferences_7.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            nightModeObserver = null,
            externalScope = backgroundScope
        )

        val newConfig = DimmerConfig(
            intensity = 0.75f,
            red = 120,
            green = 90,
            blue = 60,
            isServiceEnabled = true,
            isAutoNightModeEnabled = true,
            nightModeMultiplier = 1.75f
        )

        repository.updateConfig(newConfig)
        val persisted = repository.configFlow.first()

        assertEquals(0.75f, persisted.intensity, 0.001f)
        assertEquals(120, persisted.red)
        assertEquals(90, persisted.green)
        assertEquals(60, persisted.blue)
        assertTrue(persisted.isEnabled)
        assertTrue(persisted.isServiceEnabled)
        assertTrue(persisted.isAutoNightModeEnabled)
        assertEquals(1.75f, persisted.nightModeMultiplier, 0.001f)
    }
}
