package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminRole
import com.example.data.repository.ItOpsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("IT Ops Admin", appName)
    }

    @Test
    fun `verify repository initial state and RBAC role switching`() {
        val repository = ItOpsRepository()
        assertNotNull(repository.currentUser.value)
        assertEquals("Vaibhav Patel", repository.currentUser.value?.name)

        repository.switchRole(AdminRole.SECOPS)
        assertEquals(AdminRole.SECOPS, repository.currentUser.value?.role)

        assertTrue(repository.serverNodes.value.isNotEmpty())
        assertTrue(repository.serverLogs.value.isNotEmpty())
        assertTrue(repository.activeAlerts.value.isNotEmpty())
    }
}
