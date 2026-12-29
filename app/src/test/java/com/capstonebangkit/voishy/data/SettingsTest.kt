package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.di.DataModule
import java.io.File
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
    fun `a damaged file does not close the app`() = runBlocking {
        file.parentFile!!.mkdirs()
        file.writeText("not a settings file")
        val settings = DataModule.settings(context)
        assertEquals(false, settings.onboarded())
        settings.saveOnboarded()
        assertEquals(true, settings.onboarded())
    }
}
