package com.capstonebangkit.voishy

import android.Manifest.permission.INTERNET
import android.content.Context
import android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
import android.content.pm.PackageManager.GET_PERMISSIONS
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    private val app: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `the offline build cannot use the internet`() {
        val about = app.packageManager.getPackageInfo(app.packageName, GET_PERMISSIONS)
        assertEquals(false, INTERNET in about.requestedPermissions.orEmpty())
    }

    @Test
    fun `the journal is not in a backup`() {
        assertEquals(0, app.applicationInfo.flags and FLAG_ALLOW_BACKUP)
    }
}
