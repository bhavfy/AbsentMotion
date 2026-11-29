package app.absentmotion

import app.absentmotion.editor.gapRanges
import app.absentmotion.editor.placeInGapStarts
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

    @Test fun trailingGapEndsAtLastLayerEnd() {
        val scene = sceneOf(
            shapeNode(id = 1, start = 0, end = 1000),
            shapeNode(id = 2, start = 1000, end = 3000, attrs = mapOf("hidden" to "true")),
        )
        assertEquals(listOf(1000 to 3000), scene.gapRanges())
    }

    @Test fun placeInGapStartsLayersBackToBack() {
        val layers = listOf(
            shapeLayer(id = 1, start = 5000, end = 6000),
            shapeLayer(id = 2, start = 7000, end = 7500),
        )
        assertEquals(listOf(1L to 1000, 2L to 2000), placeInGapStarts(layers, 1000))
    }

    @Test fun placeInGapPreservesDurations() {
        val layers = listOf(
            shapeLayer(id = 1, start = 0, end = 500),
            shapeLayer(id = 2, start = 100, end = 1300),
            shapeLayer(id = 3, start = 200, end = 400),
        )
        assertEquals(listOf(1L to 2000, 2L to 2500, 3L to 3700), placeInGapStarts(layers, 2000))
    }
}
