package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.defaultTileConfigs
import com.example.model.TileId
import com.example.model.TileSize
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
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Panel 17", appName)
    }

    @Test
    fun `default tile configs contain all Android 17 tiles`() {
        val configs = defaultTileConfigs()
        assertEquals(TileId.entries.size, configs.size)
        assertTrue(configs.all { it.isEnabled })
        assertEquals(TileSize.WIDE, configs.first { it.id == TileId.INTERNET }.size)
        assertEquals(TileSize.COMPACT, configs.first { it.id == TileId.FLASHLIGHT }.size)
    }
}
