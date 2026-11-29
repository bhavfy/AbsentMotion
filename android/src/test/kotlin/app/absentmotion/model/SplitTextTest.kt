package app.absentmotion.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitTextTest {
    private val measure: (String) -> Float = { it.length * 10f }
    private val lineHeight = 20f

    @Test fun wordModeSplitsOnWhitespace() {
        val pieces = splitTextPieces("Bhavesh Sutar", SplitMode.Word, 512, "left", measure, lineHeight)
        assertEquals(listOf("Bhavesh", "Sutar"), pieces.map { it.text })
        assertEquals(-221f, pieces[0].centerX, 0.001f)
        assertEquals(-151f, pieces[1].centerX, 0.001f)
        assertEquals(0f, pieces[0].centerY, 0.001f)
    }

    @Test fun characterModeSplitsEveryCharacter() {
        val pieces = splitTextPieces("Hi", SplitMode.Character, 512, "left", measure, lineHeight)
        assertEquals(listOf("H", "i"), pieces.map { it.text })
        assertEquals(-251f, pieces[0].centerX, 0.001f)
        assertEquals(-241f, pieces[1].centerX, 0.001f)
    }

    @Test fun characterModeSkipsSpacesButKeepsTheirWidth() {
        val pieces = splitTextPieces("a b", SplitMode.Character, 512, "left", measure, lineHeight)
        assertEquals(listOf("a", "b"), pieces.map { it.text })
        assertEquals(-251f, pieces[0].centerX, 0.001f)
        assertEquals(-231f, pieces[1].centerX, 0.001f)
    }

    @Test fun lineModeSplitsOnLineBreaks() {
        val pieces = splitTextPieces("one\ntwo", SplitMode.Line, 512, "left", measure, lineHeight)
        assertEquals(listOf("one", "two"), pieces.map { it.text })
        assertEquals(-10f, pieces[0].centerY, 0.001f)
        assertEquals(10f, pieces[1].centerY, 0.001f)
    }

    @Test fun wordsWrapAtWrapWidth() {
        val pieces = splitTextPieces("aaa bbb ccc", SplitMode.Word, 35, "left", measure, lineHeight)
        assertEquals(listOf("aaa", "bbb", "ccc"), pieces.map { it.text })
        assertEquals(-20f, pieces[0].centerY, 0.001f)
        assertEquals(0f, pieces[1].centerY, 0.001f)
        assertEquals(20f, pieces[2].centerY, 0.001f)
        assertEquals(-2.5f, pieces[0].centerX, 0.001f)
    }

    @Test fun centerAlignCentersTheLine() {
        val pieces = splitTextPieces("Bhavesh Sutar", SplitMode.Word, 512, "center", measure, lineHeight)
        assertEquals(-30f, pieces[0].centerX, 0.001f)
        assertEquals(40f, pieces[1].centerX, 0.001f)
    }

    @Test fun rightAlignPushesTheLineRight() {
        val pieces = splitTextPieces("Bhavesh Sutar", SplitMode.Word, 512, "right", measure, lineHeight)
        assertEquals(161f, pieces[0].centerX, 0.001f)
        assertEquals(231f, pieces[1].centerX, 0.001f)
    }

    @Test fun oneWordGivesOnePiece() {
        val pieces = splitTextPieces("Bhavesh", SplitMode.Word, 512, "left", measure, lineHeight)
        assertEquals(listOf("Bhavesh"), pieces.map { it.text })
    }

    @Test fun emptyTextGivesNoPieces() {
        assertTrue(splitTextPieces("", SplitMode.Word, 512, "left", measure, lineHeight).isEmpty())
        assertTrue(splitTextPieces("   ", SplitMode.Word, 512, "left", measure, lineHeight).isEmpty())
    }

    @Test fun extraSpacesAreIgnoredInWordMode() {
        val pieces = splitTextPieces("  Bhavesh   Sutar  ", SplitMode.Word, 512, "left", measure, lineHeight)
        assertEquals(listOf("Bhavesh", "Sutar"), pieces.map { it.text })
    }
}
