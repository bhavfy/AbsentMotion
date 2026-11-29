package app.absentmotion.editor

import app.absentmotion.model.Scene

fun Scene.gapRanges(): List<Pair<Int, Int>> {
    val spans = layers.filter { !it.hidden }.map { it.startTime to it.endTime }.filter { it.second > it.first }.sortedBy { it.first }
    val gaps = ArrayList<Pair<Int, Int>>()
    var cursor = 0
    for ((start, end) in spans) {
        if (start > cursor) gaps += cursor to start
        cursor = maxOf(cursor, end)
    }
    return gaps
}

fun EditorState.jumpToNextGap(): Pair<Int, Int>? {
    val gaps = scene.gapRanges()
    if (gaps.isEmpty()) return null
    val index = gaps.indexOfFirst { it.first > sampleMs }.takeIf { it >= 0 } ?: 0
    frame = scene.frameAt(gaps[index].first)
    return (index + 1) to gaps.size
}
