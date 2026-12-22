package com.example.nightshift.ui

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
class DimmerViewModelTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun updateIntensity_updatesStateInRepository() = runTest {
        val testFile = tmpFolder.newFile("test_vm_prefs_1.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            externalScope = backgroundScope
        )

        repository.updateIntensity(0.5f)
        val config = repository.configFlow.first()
        assertEquals(0.5f, config.intensity, 0.001f)
    }

    @Test
    fun updateRgb_updatesStateInRepository() = runTest {
        val testFile = tmpFolder.newFile("test_vm_prefs_2.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            externalScope = backgroundScope
        )

        repository.updateRgb(255, 191, 0)
        val config = repository.configFlow.first()
        assertEquals(255, config.red)
        assertEquals(191, config.green)
        assertEquals(0, config.blue)
    }

    @Test
    fun setServiceEnabled_updatesStateInRepository() = runTest {
        val testFile = tmpFolder.newFile("test_vm_prefs_3.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            externalScope = backgroundScope
        )

        repository.setServiceEnabled(true)
        val config = repository.configFlow.first()
        assertTrue(config.isServiceEnabled)

        repository.setServiceEnabled(false)
        val config2 = repository.configFlow.first()
        assertFalse(config2.isServiceEnabled)
    }

    @Test
    fun setAutoNightModeEnabled_updatesStateInRepository() = runTest {
        val testFile = tmpFolder.newFile("test_vm_prefs_4.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            externalScope = backgroundScope
        )

        repository.setAutoNightModeEnabled(true)
        val config = repository.configFlow.first()
        assertTrue(config.isAutoNightModeEnabled)
    }

    @Test
    fun updateNightModeMultiplier_updatesStateInRepository() = runTest {
        val testFile = tmpFolder.newFile("test_vm_prefs_5.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { testFile }
        )
        val repository = DimmerRepository(
            dataStore = testDataStore,
            externalScope = backgroundScope
        )

        repository.updateNightModeMultiplier(1.8f)
        val config = repository.configFlow.first()
        assertEquals(1.8f, config.nightModeMultiplier, 0.001f)
    }

    @Test
    fun dimmerViewModel_hasSingleArgApplicationConstructor() {
        val constructor = DimmerViewModel::class.java.getConstructor(Application::class.java)
        assertEquals(1, constructor.parameterCount)
    }
}
