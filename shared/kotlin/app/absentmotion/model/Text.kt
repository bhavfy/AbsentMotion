package app.absentmotion.model

import kotlin.math.cos
import kotlin.math.sin

val Layer.content: String get() = node.child("content")?.text ?: ""
val Layer.font: String get() = node["font"] ?: ""
val Layer.textSize: Float get() = node["size"]?.finiteFloat() ?: 18f
val Layer.wrapWidth: Int get() = node["wrapWidth"]?.toIntOrNull() ?: 512
val Layer.textAlign: String get() = node["align"] ?: "left"
val Layer.onTextPath: Boolean get() = kind == "text" && effects.any { it["id"] == "absent.textpath" && it["hidden"] != "true" }
private val ControlLineBreaks = Regex("[\u000B\u000C\u0085]")
fun String.withPlainLineBreaks() = replace(ControlLineBreaks, "\n")
fun Layer.withContent(value: String) = copy(node = node.withChild("content", XmlNode("content", text = value.withPlainLineBreaks())))
fun Layer.withFont(value: String) = copy(node = node.with("font", value))
fun Layer.withTextSize(value: Float) = copy(node = node.with("size", formatFloats(floatArrayOf(value))))
fun Layer.withWrapWidth(value: Int) = copy(node = node.with("wrapWidth", "${value.coerceAtLeast(1)}"))
fun Layer.withTextAlign(value: String) = copy(node = node.with("align", value))

enum class SplitMode { Character, Word, Line }
enum class SplitPivot { PieceCenter, Original }
enum class SplitOrder { FirstOnTop, FirstOnBottom }
enum class SplitOriginal { Hide, Delete }

data class SplitPiece(val text: String, val width: Float, val centerX: Float, val centerY: Float)

private data class SplitUnit(val text: String, val width: Float, val gapAfter: Float, val blank: Boolean)

fun splitTextPieces(
    content: String,
    mode: SplitMode,
    wrapWidth: Int,
    align: String,
    measureWidth: (String) -> Float,
    lineHeight: Float,
): List<SplitPiece> {
    val spaceWidth = measureWidth(" ")
    val paragraphs = content.split('\n').let { if (it.size > 1 && it.last().isEmpty()) it.dropLast(1) else it }
    val lines = ArrayList<Pair<List<SplitUnit>, Boolean>>()
    for (paragraph in paragraphs) {
        val units = when (mode) {
            SplitMode.Line -> listOfNotNull(paragraph.takeIf { it.isNotBlank() }?.let { SplitUnit(it, measureWidth(it), 0f, false) })
            SplitMode.Word -> paragraph.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { SplitUnit(it, measureWidth(it), spaceWidth, false) }
            SplitMode.Character -> paragraph.map { SplitUnit(it.toString(), measureWidth(it.toString()), 0f, it.isWhitespace()) }
        }
        if (units.isEmpty()) {
            lines += emptyList<SplitUnit>() to true
            continue
        }
        var line = ArrayList<SplitUnit>()
        var lineWidth = 0f
        fun flush(lastOfParagraph: Boolean) {
            lines += line.toList() to lastOfParagraph
            line = ArrayList()
            lineWidth = 0f
        }
        for (unit in units) {
            val gap = if (line.isEmpty()) 0f else line.last().gapAfter
            if (line.isNotEmpty() && lineWidth + gap + unit.width > wrapWidth) flush(false)
            line += unit
            lineWidth += (if (line.size == 1) 0f else gap) + unit.width
        }
        flush(true)
    }
    val totalHeight = lines.size * lineHeight
    val pieces = ArrayList<SplitPiece>()
    lines.forEachIndexed { index, (units, lastOfParagraph) ->
        if (units.isEmpty()) return@forEachIndexed
        val lineWidth = units.sumOf { it.width.toDouble() }.toFloat() + units.dropLast(1).sumOf { it.gapAfter.toDouble() }.toFloat()
        val spaces = when (mode) {
            SplitMode.Word -> (units.size - 1).coerceAtLeast(0)
            SplitMode.Character -> units.count { it.blank }
            SplitMode.Line -> 0
        }
        val justify = align == "justify" && !lastOfParagraph && spaces > 0
        val extra = if (justify) (wrapWidth - lineWidth) / spaces else 0f
        val alignOffset = when (align) {
            "center" -> (wrapWidth - lineWidth) / 2f
            "right" -> wrapWidth - lineWidth
            else -> 0f
        }
        val centerY = -totalHeight / 2f + index * lineHeight + lineHeight / 2f
        var x = alignOffset
        for ((i, unit) in units.withIndex()) {
            if (!unit.blank) pieces += SplitPiece(unit.text, unit.width, -wrapWidth / 2f + x + unit.width / 2f, centerY)
            val extraAfter = if (!justify) 0f else when (mode) {
                SplitMode.Character -> if (unit.blank) extra else 0f
                else -> if (i < units.size - 1) extra else 0f
            }
            x += unit.width + unit.gapAfter + extraAfter
        }
    }
    return pieces
}
fun Layer.textSpacing(name: String, fallback: Float): Float = node.children
    .firstOrNull { it.name == "effect" && it["id"] in app.absentmotion.engine.TextSpacingEffects && it["hidden"] != "true" }
    ?.children?.firstOrNull { it.name == "property" && it["name"] == name }
    ?.valueAt(t)?.finiteFloat() ?: fallback

val Layer.fontWeight: Float? get() = effects.lastOrNull { it["id"] == app.absentmotion.engine.FONT_WEIGHT_EFFECT && it["hidden"] != "true" }
    ?.let { e -> (e.children.firstOrNull { it.name == "property" && it["name"] == "weight" }?.valueAt(t)?.finiteFloat() ?: 400f).coerceIn(1f, 1000f) }

fun Layer.withShiftedLocation(dx: Float, dy: Float): Layer {
    if (dx == 0f && dy == 0f) return this
    val transform = node.child("transform") ?: XmlNode("transform")
    val location = transform.child("location") ?: XmlNode("location", mapOf("value" to "0,0,0"))
    fun translated(value: String?): String {
        val parts = value?.split(',')?.map { it.finiteFloat() ?: 0f } ?: emptyList()
        val values = FloatArray(maxOf(3, parts.size)) { parts.getOrElse(it) { 0f } }
        values[0] += dx
        values[1] += dy
        return formatFloats(values)
    }
    val moved = location.copy(attrs = if (location["value"] != null) location.attrs + ("value" to translated(location["value"])) else location.attrs,
        children = location.children.map { if (it.name == "kf") it.with("v", translated(it["v"])) else it })
    return copy(node = node.withChild("transform", transform.withChild("location", moved)))
}

fun Layer.withPivot(x: Float, y: Float, z: Float): Layer {
    val transform = node.child("transform") ?: XmlNode("transform")
    return copy(node = node.withChild("transform", transform.withChild("pivot", XmlNode("pivot", mapOf("value" to formatFloats(floatArrayOf(x, y, z)))))))
}

fun Layer.withResizedTextWrap(width: Int): Layer {
    val offset = when (textAlign) { "center" -> 0f; "right" -> -(width - wrapWidth) / 2f; else -> (width - wrapWidth) / 2f }
    if (offset == 0f) return withWrapWidth(width)
    val turn = Math.toRadians(transform("rotation", 0f)[0].toDouble())
    val along = offset * scale[0]
    val transform = node.child("transform") ?: XmlNode("transform")
    val location = transform.child("location") ?: XmlNode("location", mapOf("value" to "0,0,0"))
    fun translated(value: String?): String {
        val parts = value?.split(',')?.map { it.finiteFloat() ?: 0f } ?: emptyList()
        val values = FloatArray(maxOf(3, parts.size)) { parts.getOrElse(it) { 0f } }
        values[0] += (along * cos(turn)).toFloat()
        values[1] += (along * sin(turn)).toFloat()
        return formatFloats(values)
    }
    val moved = location.copy(attrs = if (location["value"] != null) location.attrs + ("value" to translated(location["value"])) else location.attrs,
        children = location.children.map { if (it.name == "kf") it.with("v", translated(it["v"])) else it })
    return copy(node = node.with("wrapWidth", "$width")
        .withChild("transform", transform.withChild("location", moved)))
}
