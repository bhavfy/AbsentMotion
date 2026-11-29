package app.absentmotion.editor

import app.absentmotion.model.Layer
import app.absentmotion.model.Scene

fun Scene.gapRanges(): List<Pair<Int, Int>> {
    val spans = layers.filter { !it.hidden }.map { it.startTime to it.endTime }.filter { it.second > it.first }.sortedBy { it.first }
    val end = layers.map { it.endTime }.filter { it > 0 }.maxOrNull() ?: 0
    val gaps = ArrayList<Pair<Int, Int>>()
    var cursor = 0
    for ((start, end) in spans) {
        if (start > cursor) gaps += cursor to start
        cursor = maxOf(cursor, end)
    }
    if (end > cursor) gaps += cursor to end
    return gaps
}

fun EditorState.nextGap(): Pair<Int, Int>? {
    val gaps = scene.gapRanges()
    if (gaps.isEmpty()) return null
    val index = gaps.indexOfFirst { it.first > sampleMs }.takeIf { it >= 0 } ?: 0
    return gaps[index]
}

fun EditorState.jumpToNextGap(): Pair<Int, Int>? {
    val gap = nextGap() ?: return null
    frame = scene.frameAt(gap.first)
    val gaps = scene.gapRanges()
    return (gaps.indexOf(gap) + 1) to gaps.size
}

fun placeInGapStarts(layers: List<Layer>, startMs: Int): List<Pair<Long, Int>> {
    var cursor = startMs
    return layers.map { layer ->
        val start = cursor
        cursor += layer.endTime - layer.startTime
        layer.id to start
    }
}

fun EditorState.placeLayersInGap(ids: List<Long>, gap: Pair<Int, Int>, startMs: Int) {
    val start = startMs.coerceIn(gap.first, gap.second)
    val moving = scene.layers.filter { it.id in ids }.sortedBy { it.startTime }
    val starts = placeInGapStarts(moving, start)
    edit { scene -> starts.fold(scene) { acc, (id, at) -> acc.update(id) { it.movedTo(at) } } }
}
