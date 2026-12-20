package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.decor.DecorProductDatabase
import com.example.decor.DecorSystemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Wade Pro and decor database initializes all 15 systems`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Wade Pro", appName)

        val db = DecorProductDatabase(context)
        val products = db.products.value
        assertTrue(products.size >= 15)
        for (system in DecorSystemType.entries) {
            assertTrue(
                "DecorProductDatabase missing system ${system.name}",
                products.any { it.systemType == system }
            )
        }
    }
}
