package com.laion.minimalcam

import org.junit.Assert.assertEquals
import org.junit.Test

class IconOrientationTest {
    @Test
    fun `giro dos icones segue a gravidade`() {
        assertEquals(0, iconRotationForGravity(0f, 9.81f, 0f))
        assertEquals(90, iconRotationForGravity(9.81f, 0f, 0f))
        assertEquals(180, iconRotationForGravity(0f, -9.81f, 0f))
        assertEquals(270, iconRotationForGravity(-9.81f, 0f, 0f))
    }

    @Test
    fun `deitado na mesa nao gira os icones`() {
        assertEquals(0, iconRotationForGravity(0.27f, 0f, 9.8f))
        assertEquals(90, iconRotationForGravity(0.27f, 0f, 9.8f, current = 90))
    }

    @Test
    fun `so gira quando inclina o suficiente`() {
        assertEquals(0, iconRotationForGravity(3.36f, 0f, 9.22f))
        assertEquals(90, iconRotationForGravity(5.05f, 0f, 8.41f))
    }

    @Test
    fun `inclinacao pequena nao gira os icones`() {
        assertEquals(0, iconRotationForGravity(-7.51f, 6.31f, 0f))
        assertEquals(270, iconRotationForGravity(-8.58f, 4.76f, 0f))
        assertEquals(90, iconRotationForGravity(5.63f, 8.03f, 0f, current = 90))
        assertEquals(0, iconRotationForGravity(4.76f, 8.58f, 0f, current = 90))
    }
}
