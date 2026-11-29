package app.absentmotion

import app.absentmotion.editor.allKeys
import app.absentmotion.editor.withAnimationPasted
import app.absentmotion.model.Layer
import app.absentmotion.model.PropRef
import app.absentmotion.model.Scene
import app.absentmotion.model.XmlNode
import app.absentmotion.model.keyframes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class KeyframeCopyPasteTest {
    private val scene = Scene.create("t", 100, 100, 30, 0)
    private val end = 1999
    private val strength = PropRef.effect(0, "strength")

    private fun kfAt(t: Float, v: String) = XmlNode("kf", mapOf("t" to String.format(Locale.US, "%.6f", t), "v" to v))

    private fun layer(location: List<XmlNode>, rotation: List<XmlNode> = emptyList(), effect: List<XmlNode> = emptyList()) =
        shapeLayer(end = end, children = listOf(
            XmlNode("transform", children = listOf(XmlNode("location", children = location), XmlNode("rotation", children = rotation))),
            XmlNode("effect", mapOf("id" to "blur"), listOf(XmlNode("property", mapOf("name" to "strength", "type" to "float"), effect))),
        ))

    private fun layerNoEffect(location: List<XmlNode>) =
        shapeLayer(end = end, children = listOf(
            XmlNode("transform", children = listOf(XmlNode("location", children = location), XmlNode("rotation", children = emptyList()))),
        ))

    private fun Layer.keys(ref: PropRef) = keyframes(ref).map { it.t to it.v }

    private fun assertKeys(expected: List<Pair<Float, String>>, actual: List<Pair<Float, String>>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) ->
            assertEquals(e.first, a.first, 0.000001f)
            assertEquals(e.second, a.second)
        }
    }

    @Test fun copiesEveryKeyframedProperty() {
        val source = layer(listOf(kfAt(0.1f, "a"), kfAt(0.4f, "b")), listOf(kfAt(0.2f, "r")), listOf(kfAt(0.1f, "s"), kfAt(0.5f, "z")))
        val anim = source.allKeys()
        assertEquals(3, anim.size)
        val pasted = layer(emptyList()).withAnimationPasted(anim, 0.25f)
        assertKeys(listOf(0.25f to "a", 0.55f to "b"), pasted.keys(PropRef.Location))
        assertKeys(listOf(0.35f to "r"), pasted.keys(PropRef.Rotation))
        assertKeys(listOf(0.25f to "s", 0.65f to "z"), pasted.keys(strength))
    }

    @Test fun skipsPropertiesTheTargetDoesNotHave() {
        val source = layer(listOf(kfAt(0.1f, "a")), effect = listOf(kfAt(0.1f, "s")))
        val pasted = layerNoEffect(emptyList()).withAnimationPasted(source.allKeys(), 0.25f)
        assertKeys(listOf(0.25f to "a"), pasted.keys(PropRef.Location))
        assertTrue(pasted.keys(strength).isEmpty())
        assertEquals(null, pasted.node.child("effect"))
    }

    @Test fun dropsKeysThatShiftPastTheLayerEnd() {
        val source = layer(listOf(kfAt(0.1f, "a"), kfAt(0.9f, "b")))
        val pasted = layer(emptyList()).withAnimationPasted(source.allKeys(), 0.8f)
        assertKeys(listOf(0.8f to "a"), pasted.keys(PropRef.Location))
    }

    @Test fun pasteReplacesExistingKeys() {
        val source = layer(listOf(kfAt(0.1f, "a"), kfAt(0.4f, "b")))
        val target = layer(listOf(kfAt(0.3f, "old")))
        val pasted = target.withAnimationPasted(source.allKeys(), 0.25f)
        assertKeys(listOf(0.25f to "a", 0.55f to "b"), pasted.keys(PropRef.Location))
    }

    @Test fun emptySourceCopiesNothing() {
        val source = layer(emptyList())
        assertTrue(source.allKeys().isEmpty())
        assertSame(source, source.withAnimationPasted(emptyList(), 0.5f))
    }
}
