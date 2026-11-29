package app.absentmotion

import app.absentmotion.editor.cropExtra
import app.absentmotion.editor.stabKey
import app.absentmotion.model.Scene
import app.absentmotion.model.XmlNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class StabilizerCropTest {
    private fun effect(crop: String?, level: String = "2"): XmlNode {
        val props = listOfNotNull(
            XmlNode("property", mapOf("name" to "stabilization", "value" to level)),
            crop?.let { XmlNode("property", mapOf("name" to "crop", "value" to it)) },
        )
        return XmlNode("effect", mapOf("id" to "absent.stabilizer"), props)
    }

    @Test fun cropDefaultsToZero() {
        assertEquals(0f, cropExtra(effect(null)), 0.000001f)
    }

    @Test fun cropReadsValue() {
        assertEquals(0.2f, cropExtra(effect("0.2")), 0.000001f)
    }

    @Test fun cropClampsToThirtyPercent() {
        assertEquals(0.3f, cropExtra(effect("0.9")), 0.000001f)
    }

    @Test fun cropChangesTheStabKey() {
        val scene = Scene.create("t", 100, 100, 30, 0)
        val layer = shapeLayer(start = 0, end = 2000)
        assertNotEquals(scene.stabKey(layer, effect(null)), scene.stabKey(layer, effect("0.2")))
    }
}
