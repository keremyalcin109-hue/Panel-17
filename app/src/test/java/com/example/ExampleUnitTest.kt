package com.example

import com.example.data.defaultTileConfigs
import com.example.model.TileId
import com.example.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun default_tile_configs_are_ordered_and_complete() {
        val configs = defaultTileConfigs()
        assertEquals(TileId.entries.size, configs.size)
        assertTrue(configs.all { it.isEnabled })
        assertEquals(listOf(0, 1, 2, 3), configs.take(4).map { it.order })
        assertEquals(TileSize.WIDE, configs.first { it.id == TileId.INTERNET }.size)
        assertEquals(TileSize.COMPACT, configs.first { it.id == TileId.FLASHLIGHT }.size)
    }
}
