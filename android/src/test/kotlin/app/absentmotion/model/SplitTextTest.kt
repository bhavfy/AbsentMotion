package app.absentmotion.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitTextTest {
    private fun textLayer(text: String) =
        Layer(XmlNode("text", linkedMapOf("id" to "10", "startTime" to "0", "endTime" to "2999"))).withContent(text)

    private fun shapeLayer() =
        Layer(XmlNode("shape", linkedMapOf("id" to "11", "startTime" to "0", "endTime" to "2999", "s" to ".rect")))

    @Test fun twoWordsSplitInTheMiddle() {
        assertEquals(listOf("Bhavesh", "Sutar"), textLayer("Bhavesh Sutar").splitTextHalves())
    }

    @Test fun threeWordsSplitAfterTheFirstWord() {
        assertEquals(listOf("Ram", "Kumar Sharma"), textLayer("Ram Kumar Sharma").splitTextHalves())
    }

    @Test fun oneWordDoesNotSplit() {
        assertTrue(textLayer("Bhavesh").splitTextHalves().isEmpty())
    }

    @Test fun emptyTextDoesNotSplit() {
        assertTrue(textLayer("").splitTextHalves().isEmpty())
    }

    @Test fun nonTextLayersDoNotSplit() {
        assertTrue(shapeLayer().splitTextHalves().isEmpty())
    }

    @Test fun extraSpacesAreIgnored() {
        assertEquals(listOf("Bhavesh", "Sutar"), textLayer("  Bhavesh   Sutar  ").splitTextHalves())
    }
}
