package app.absentmotion

import app.absentmotion.editor.shiftedAfter
import app.absentmotion.model.Scene
import org.junit.Assert.assertEquals
import org.junit.Test

class RippleDeleteTest {
    private fun scene() = sceneOf(
        shapeNode(id = 1, start = 0, end = 1000),
        shapeNode(id = 2, start = 1000, end = 2000),
        shapeNode(id = 3, start = 3000, end = 4000),
        shapeNode(id = 4, start = 500, end = 1500),
        shapeNode(id = 5, start = 3000, end = 3500, parent = 3),
        shapeNode(id = 6, start = 1500, end = 1800, parent = 3),
    )

    private fun Scene.times(id: Long) = layer(id)!!.let { it.startTime to it.endTime }

    @Test fun shiftsLayersStartingAfterTheDeletedClip() {
        val after = scene().remove(2).shiftedAfter(2000, -1000)
        assertEquals(0 to 1000, after.times(1))
        assertEquals(2000 to 3000, after.times(3))
    }

    @Test fun leavesOverlappingLayersUntouched() {
        val after = scene().remove(2).shiftedAfter(2000, -1000)
        assertEquals(500 to 1500, after.times(4))
    }

    @Test fun shiftsParentedChildrenWithTheirParent() {
        val after = scene().remove(2).shiftedAfter(2000, -1000)
        assertEquals(2000 to 2500, after.times(5))
        assertEquals(500 to 800, after.times(6))
    }

    @Test fun noShiftWhenNothingStartsAfter() {
        val after = scene().remove(3).shiftedAfter(4000, -1000)
        assertEquals(0 to 1000, after.times(1))
        assertEquals(1000 to 2000, after.times(2))
    }
}
