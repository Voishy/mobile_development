package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.di.DataModule
import java.io.File
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.filesDir, "datastore/settings.preferences_pb")

    @Test
    fun `the first pages are shown once`() = runBlocking {
        val settings = DataModule.settings(context)
        assertEquals(false, settings.onboarded())
        settings.saveOnboarded()
        assertEquals(true, settings.onboarded())
        assertEquals(true, file.exists())
    }

    @Test
    fun `the region is American until another one is chosen`() = runBlocking {
        var stored = emptyPreferences()
        val settings = Settings(object : DataStore<Preferences> {
            override val data get() = flowOf(stored)
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences) =
                transform(stored).also { stored = it }
        })
        assertEquals(Region.US, settings.region())
        settings.saveRegion(Region.UK)
        assertEquals(Region.UK, settings.region())
        // A later version could have more of them.
        stored = preferencesOf(stringPreferencesKey("region") to "XX")
        assertEquals(Region.US, settings.region())
    }

    @Test
    fun `a damaged file does not close the app`() = runBlocking {
        file.parentFile!!.mkdirs()
        file.writeText("not a settings file")
        val settings = DataModule.settings(context)
        assertEquals(false, settings.onboarded())
        settings.saveOnboarded()
        assertEquals(true, settings.onboarded())
    }
}
