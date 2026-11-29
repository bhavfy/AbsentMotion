package app.absentmotion

import app.absentmotion.editor.gapRanges
import org.junit.Assert.assertEquals
import org.junit.Test

class GapFinderTest {
    @Test fun findsGapsBetweenClips() {
        val scene = sceneOf(
            shapeNode(id = 1, start = 0, end = 1000),
            shapeNode(id = 2, start = 2000, end = 3000),
            shapeNode(id = 3, start = 3500, end = 4000),
        )
        assertEquals(listOf(1000 to 2000, 3000 to 3500), scene.gapRanges())
    }

    @Test fun findsLeadingGap() {
        val scene = sceneOf(shapeNode(id = 1, start = 500, end = 1000))
        assertEquals(listOf(0 to 500), scene.gapRanges())
    }

    @Test fun noGapsWhenContinuous() {
        val scene = sceneOf(
            shapeNode(id = 1, start = 0, end = 1000),
            shapeNode(id = 2, start = 1000, end = 2000),
        )
        assertEquals(emptyList<Pair<Int, Int>>(), scene.gapRanges())
    }

    @Test fun overlappingClipsLeaveNoGap() {
        val scene = sceneOf(
            shapeNode(id = 1, start = 0, end = 2000),
            shapeNode(id = 2, start = 1000, end = 3000),
        )
        assertEquals(emptyList<Pair<Int, Int>>(), scene.gapRanges())
    }

    @Test fun hiddenLayersDoNotCoverGaps() {
        val scene = sceneOf(
            shapeNode(id = 1, start = 0, end = 1000),
            shapeNode(id = 2, start = 1000, end = 2000, attrs = mapOf("hidden" to "true")),
        )
        assertEquals(listOf(1000 to 2000), scene.gapRanges())
    }
}
