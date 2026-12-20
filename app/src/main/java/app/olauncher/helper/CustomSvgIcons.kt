package app.olauncher.helper

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Xml
import androidx.annotation.ColorInt
import androidx.core.graphics.PathParser
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.StringReader
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.tan

/**
 * Local-only importer and monochrome renderer for user-provided SVG icons.
 *
 * Security & privacy:
 * - Reads only from the URI explicitly chosen by the user via Android's document picker.
 * - Uses [XmlPullParser] with DTD/external entities disabled (no XXE).
 * - Enforces strict file size ([MAX_BYTES]) and shape count ([MAX_SHAPES]) limits.
 * - Stores files under `filesDir/custom_icons/`, which is excluded from cloud & device backups.
 */
object CustomSvgIcons {

    const val MAX_BYTES = 256 * 1024
    const val MAX_SHAPES = 128
    const val MAX_CUSTOM_ICONS = 64

    private const val DIR_NAME = "custom_icons"
    private const val INDEX_FILE = "index.json"
    private val ID_PATTERN = Regex("^[a-zA-Z0-9_-]{1,64}$")

    private val CMD_PATTERN = Regex("[MmZzLlHhVvCcSsQqTtAa]")
    private val NUM_PATTERN = Regex("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?")
    private val TRANSFORM_OP_PATTERN = Regex("([a-zA-Z]+)\\s*\\(([^)]*)\\)")
    private val PARAM_COUNTS = mapOf(
        'M' to 2, 'm' to 2, 'L' to 2, 'l' to 2, 'T' to 2, 't' to 2,
        'H' to 1, 'h' to 1, 'V' to 1, 'v' to 1,
        'S' to 4, 's' to 4, 'Q' to 4, 'q' to 4,
        'C' to 6, 'c' to 6, 'A' to 7, 'a' to 7,
        'Z' to 0, 'z' to 0,
    )

    data class CustomIcon(val id: String, val label: String)

    internal data class ParsedShape(
        val pathData: String,
        val fill: Boolean,
        val stroke: Boolean,
        val strokeWidth: Float,
        val evenOdd: Boolean,
        val transform: List<Float>? = null,
    )

    internal data class ParsedSvg(
        val viewBox: RectF,
        val shapes: List<ParsedShape>,
    )

    private val cache = LruCache<String, ParsedSvg>(64)

    fun importFromUri(context: Context, uri: Uri): CustomIcon? {
        val raw = readLimitedUtf8(context, uri) ?: return null
        val parsed = parseSvg(raw) ?: return null
        val label = resolveDisplayName(context, uri)
        return save(context, raw, label, parsed)
    }

    internal fun save(
        context: Context,
        svgText: String,
        label: String,
        preParsed: ParsedSvg? = null,
    ): CustomIcon? {
        if (svgText.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return null
        val parsed = preParsed ?: parseSvg(svgText) ?: return null
        val dir = iconsDir(context)
        val existing = list(context)
        if (existing.size >= MAX_CUSTOM_ICONS) return null

        val id = UUID.randomUUID().toString().replace("-", "")
        val cleanLabel = label.trim().ifBlank { "Custom icon" }.take(32)
        val outFile = File(dir, "$id.svg")
        outFile.writeText(svgText, Charsets.UTF_8)
        val icon = CustomIcon(id = id, label = cleanLabel)
        writeIndex(dir, listOf(icon) + existing)
        cache.put(id, parsed)
        return icon
    }

    fun list(context: Context): List<CustomIcon> {
        val dir = iconsDir(context)
        val indexFile = File(dir, INDEX_FILE)
        if (!indexFile.isFile) return emptyList()
        val array = runCatching { JSONArray(indexFile.readText(Charsets.UTF_8)) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { idx ->
            val obj = array.optJSONObject(idx) ?: return@mapNotNull null
            val id = obj.optString("id")
            if (!ID_PATTERN.matches(id) || !File(dir, "$id.svg").isFile) return@mapNotNull null
            CustomIcon(id = id, label = obj.optString("label").ifBlank { "Custom icon" })
        }
    }

    fun labelFor(context: Context, id: String): String? {
        if (!ID_PATTERN.matches(id)) return null
        return list(context).firstOrNull { it.id == id }?.label
    }

    fun delete(context: Context, id: String) {
        if (!ID_PATTERN.matches(id)) return
        val dir = iconsDir(context)
        File(dir, "$id.svg").delete()
        cache.remove(id)
        val remaining = list(context).filterNot { it.id == id }
        writeIndex(dir, remaining)
    }

    fun loadDrawable(context: Context, id: String, @ColorInt tint: Int): Drawable? {
        if (!ID_PATTERN.matches(id)) return null
        val parsed = cache.get(id) ?: run {
            val file = File(iconsDir(context), "$id.svg")
            if (!file.isFile || file.length() > MAX_BYTES) return null
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
            parseSvg(text)?.also { cache.put(id, it) } ?: return null
        }
        return SvgDrawable(parsed, tint)
    }

    internal fun parseSvg(svgText: String): ParsedSvg? {
        if (svgText.isBlank() || svgText.length > MAX_BYTES) return null
        return runCatching {
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(svgText))
            }

            var viewBox: RectF? = null
            var seenSvgRoot = false
            val shapes = mutableListOf<ParsedShape>()
            val ignoredTags = setOf("defs", "clippath", "mask", "style", "title", "desc", "metadata")
            var ignoreDepth = 0

            data class StyleState(
                val fill: String?,
                val stroke: String?,
                val strokeWidth: Float,
                val evenOdd: Boolean,
                val fillOpacity: Float,
                val strokeOpacity: Float,
                val displayNone: Boolean,
                val visibilityHidden: Boolean,
                val transform: Matrix,
            )

            val styleStack = ArrayDeque<StyleState>()
            styleStack.addLast(
                StyleState(
                    fill = null,
                    stroke = null,
                    strokeWidth = 2f,
                    evenOdd = false,
                    fillOpacity = 1f,
                    strokeOpacity = 1f,
                    displayNone = false,
                    visibilityHidden = false,
                    transform = Matrix(),
                )
            )

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase()
                        if (ignoreDepth > 0 || tag in ignoredTags) {
                            ignoreDepth++
                        } else {
                            val parent = styleStack.last()
                            val inlineStyle = parseInlineStyle(attr(parser, "style"))
                            fun prop(name: String): String? = inlineStyle[name] ?: attr(parser, name)

                            val fillAttr = prop("fill")
                            val strokeAttr = prop("stroke")
                            val swAttr = prop("stroke-width")?.removeSuffix("px")?.toFloatOrNull()
                            val fillRule = prop("fill-rule")
                            val fillOpacityAttr = prop("fill-opacity")?.toFloatOrNull()
                            val strokeOpacityAttr = prop("stroke-opacity")?.toFloatOrNull()
                            val opacityAttr = prop("opacity")?.toFloatOrNull()
                            val displayAttr = prop("display")
                            val visibilityAttr = prop("visibility")
                            val nextDisplayNone = parent.displayNone ||
                                displayAttr.equals("none", true) ||
                                (opacityAttr != null && opacityAttr <= 0f)
                            val nextVisibilityHidden = when {
                                visibilityAttr.equals("hidden", true) || visibilityAttr.equals("collapse", true) -> true
                                visibilityAttr.equals("visible", true) -> false
                                else -> parent.visibilityHidden
                            }
                            val transformAttr = prop("transform")
                            val nextTransform = Matrix(parent.transform)
                            if (!transformAttr.isNullOrBlank()) {
                                val local = parseTransform(transformAttr) ?: return null
                                nextTransform.preConcat(local)
                            }
                            val next = StyleState(
                                fill = fillAttr ?: parent.fill,
                                stroke = strokeAttr ?: parent.stroke,
                                strokeWidth = swAttr ?: parent.strokeWidth,
                                evenOdd = if (fillRule != null) fillRule.equals("evenodd", true) else parent.evenOdd,
                                fillOpacity = fillOpacityAttr ?: parent.fillOpacity,
                                strokeOpacity = strokeOpacityAttr ?: parent.strokeOpacity,
                                displayNone = nextDisplayNone,
                                visibilityHidden = nextVisibilityHidden,
                                transform = nextTransform,
                            )
                            styleStack.addLast(next)

                            if (tag == "svg") {
                                seenSvgRoot = true
                                viewBox = parseViewBox(parser)
                            } else if (seenSvgRoot && !next.displayNone && !next.visibilityHidden && shapes.size < MAX_SHAPES) {
                                val pathData = elementToPathData(tag, parser)
                                if (!pathData.isNullOrBlank()) {
                                    // Verify PathParser accepts it before keeping.
                                    val validPath = runCatching { PathParser.createPathFromPathData(pathData) }.getOrNull()
                                    if (validPath != null) {
                                        val hasStroke = next.stroke != null &&
                                            !next.stroke.equals("none", true) &&
                                            !next.stroke.equals("transparent", true) &&
                                            next.strokeOpacity > 0f
                                        val explicitNoFill = next.fill?.equals("none", true) == true ||
                                            next.fill?.equals("transparent", true) == true
                                        val hasFill = !explicitNoFill &&
                                            next.fillOpacity > 0f &&
                                            (next.fill != null || !hasStroke)
                                        if (hasFill || hasStroke) {
                                            val matrixValues = if (next.transform.isIdentity) {
                                                null
                                            } else {
                                                FloatArray(9).also { next.transform.getValues(it) }.toList()
                                            }
                                            shapes += ParsedShape(
                                                pathData = pathData,
                                                fill = hasFill,
                                                stroke = hasStroke,
                                                strokeWidth = next.strokeWidth.coerceIn(0.25f, 8f),
                                                evenOdd = next.evenOdd,
                                                transform = matrixValues,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        if (ignoreDepth > 0) {
                            ignoreDepth--
                        } else if (styleStack.size > 1) {
                            styleStack.removeLast()
                        }
                    }
                }
                event = parser.next()
            }

            if (!seenSvgRoot || shapes.isEmpty()) return null
            val vb = viewBox ?: RectF(0f, 0f, 24f, 24f)
            if (vb.width() <= 0f || vb.height() <= 0f) return null
            ParsedSvg(vb, shapes)
        }.getOrNull()
    }

    private fun parseViewBox(parser: XmlPullParser): RectF {
        val vb = attr(parser, "viewBox")
        if (!vb.isNullOrBlank()) {
            val nums = NUM_PATTERN.findAll(vb).mapNotNull { it.value.toFloatOrNull() }.toList()
            if (nums.size == 4 && nums[2] > 0f && nums[3] > 0f) {
                return RectF(nums[0], nums[1], nums[0] + nums[2], nums[1] + nums[3])
            }
        }
        val w = parseDimension(attr(parser, "width")) ?: 24f
        val h = parseDimension(attr(parser, "height")) ?: 24f
        return RectF(0f, 0f, w, h)
    }

    private fun parseDimension(raw: String?): Float? {
        if (raw.isNullOrBlank() || raw.endsWith("%")) return null
        return NUM_PATTERN.find(raw)?.value?.toFloatOrNull()?.takeIf { it > 0f }
    }

    private fun elementToPathData(tag: String, parser: XmlPullParser): String? = when (tag) {
        "path" -> attr(parser, "d")?.let(::normalizePathData)
        "line" -> {
            val x1 = attrFloat(parser, "x1")
            val y1 = attrFloat(parser, "y1")
            val x2 = attrFloat(parser, "x2")
            val y2 = attrFloat(parser, "y2")
            "M $x1 $y1 L $x2 $y2"
        }
        "circle" -> {
            val cx = attrFloat(parser, "cx")
            val cy = attrFloat(parser, "cy")
            val r = attrFloat(parser, "r")
            if (r <= 0f) null
            else "M ${cx - r} $cy a $r $r 0 1 0 ${2 * r} 0 a $r $r 0 1 0 ${-2 * r} 0 Z"
        }
        "ellipse" -> {
            val cx = attrFloat(parser, "cx")
            val cy = attrFloat(parser, "cy")
            val rx = attrFloat(parser, "rx")
            val ry = attrFloat(parser, "ry")
            if (rx <= 0f || ry <= 0f) null
            else "M ${cx - rx} $cy a $rx $ry 0 1 0 ${2 * rx} 0 a $rx $ry 0 1 0 ${-2 * rx} 0 Z"
        }
        "rect" -> {
            val x = attrFloat(parser, "x")
            val y = attrFloat(parser, "y")
            val w = attrFloat(parser, "width")
            val h = attrFloat(parser, "height")
            val rxRaw = attrFloat(parser, "rx", attrFloat(parser, "ry", 0f))
            val ryRaw = attrFloat(parser, "ry", rxRaw)
            val rx = rxRaw.coerceIn(0f, w / 2f)
            val ry = ryRaw.coerceIn(0f, h / 2f)
            if (w <= 0f || h <= 0f) null
            else if (rx <= 0f && ry <= 0f) "M $x $y h $w v $h h ${-w} Z"
            else "M ${x + rx} $y h ${w - 2 * rx} a $rx $ry 0 0 1 $rx $ry v ${h - 2 * ry} a $rx $ry 0 0 1 ${-rx} $ry h ${-(w - 2 * rx)} a $rx $ry 0 0 1 ${-rx} ${-ry} v ${-(h - 2 * ry)} a $rx $ry 0 0 1 $rx ${-ry} Z"
        }
        "polyline", "polygon" -> {
            val pts = NUM_PATTERN.findAll(attr(parser, "points").orEmpty())
                .mapNotNull { it.value.toFloatOrNull() }
                .toList()
            if (pts.size < 4) null
            else buildString {
                append("M ${pts[0]} ${pts[1]}")
                var i = 2
                while (i + 1 < pts.size) {
                    append(" L ${pts[i]} ${pts[i + 1]}")
                    i += 2
                }
                if (tag == "polygon") append(" Z")
            }
        }
        else -> null
    }

    /** Inserts spaces around compact SVG arc flags (e.g. `a1 1 0 00-1 0`) so PathParser always succeeds. */
    internal fun normalizePathData(d: String): String? {
        val out = StringBuilder(d.length + 16)
        var i = 0
        val n = d.length
        var cmd = '\u0000'
        while (i < n) {
            val start = i
            val ch = d[i]
            if (ch.isWhitespace() || ch == ',') {
                i++
                continue
            }
            if (CMD_PATTERN.matches(ch.toString())) {
                if (out.isNotEmpty()) out.append(' ')
                out.append(ch)
                // Close-path takes no parameters; require an explicit command afterward.
                cmd = if (ch == 'Z' || ch == 'z') '\u0000' else ch
                i++
                continue
            }
            val count = PARAM_COUNTS[cmd] ?: return null
            if (count <= 0) return null
            if (cmd == 'A' || cmd == 'a') {
                for (p in 0 until 7) {
                    while (i < n && (d[i].isWhitespace() || d[i] == ',')) i++
                    if (p == 3 || p == 4) {
                        if (i >= n || (d[i] != '0' && d[i] != '1')) return null
                        out.append(' ').append(d[i])
                        i++
                    } else {
                        val m = NUM_PATTERN.matchAt(d, i) ?: return null
                        out.append(' ').append(m.value)
                        i = m.range.last + 1
                    }
                }
            } else {
                for (p in 0 until count) {
                    while (i < n && (d[i].isWhitespace() || d[i] == ',')) i++
                    val m = NUM_PATTERN.matchAt(d, i) ?: return null
                    out.append(' ').append(m.value)
                    i = m.range.last + 1
                }
            }
            if (i <= start) return null
            if (cmd == 'M') cmd = 'L'
            else if (cmd == 'm') cmd = 'l'
        }
        return out.toString().takeIf { it.isNotBlank() }
    }

    /** Parses an SVG `transform` attribute into an Android [Matrix], returning null if unsupported or malformed. */
    internal fun parseTransform(raw: String): Matrix? {
        val result = Matrix()
        var pos = 0
        val len = raw.length
        var sawOp = false
        while (pos < len) {
            while (pos < len && (raw[pos].isWhitespace() || raw[pos] == ',')) pos++
            if (pos >= len) break
            val match = TRANSFORM_OP_PATTERN.matchAt(raw, pos) ?: return null
            val fn = match.groupValues[1].lowercase()
            val args = NUM_PATTERN.findAll(match.groupValues[2])
                .mapNotNull { it.value.toFloatOrNull()?.takeIf { v -> v.isFinite() } }
                .toList()
            // Reject stray non-numeric garbage inside the argument list.
            val cleanedArgs = NUM_PATTERN.replace(match.groupValues[2], "").replace(",", "").trim()
            if (cleanedArgs.isNotEmpty()) return null

            val op = Matrix()
            when (fn) {
                "translate" -> when (args.size) {
                    1 -> op.setTranslate(args[0], 0f)
                    2 -> op.setTranslate(args[0], args[1])
                    else -> return null
                }
                "scale" -> when (args.size) {
                    1 -> op.setScale(args[0], args[0])
                    2 -> op.setScale(args[0], args[1])
                    else -> return null
                }
                "rotate" -> when (args.size) {
                    1 -> op.setRotate(args[0])
                    3 -> op.setRotate(args[0], args[1], args[2])
                    else -> return null
                }
                "skewx" -> if (args.size == 1) {
                    val skew = tan(Math.toRadians(args[0].toDouble())).toFloat()
                    if (!skew.isFinite() || abs(skew) > 1e6f) return null
                    op.setSkew(skew, 0f)
                } else return null
                "skewy" -> if (args.size == 1) {
                    val skew = tan(Math.toRadians(args[0].toDouble())).toFloat()
                    if (!skew.isFinite() || abs(skew) > 1e6f) return null
                    op.setSkew(0f, skew)
                } else return null
                "matrix" -> if (args.size == 6) {
                    op.setValues(
                        floatArrayOf(
                            args[0], args[2], args[4],
                            args[1], args[3], args[5],
                            0f, 0f, 1f,
                        )
                    )
                } else return null
                else -> return null
            }
            result.preConcat(op)
            sawOp = true
            pos = match.range.last + 1
        }
        return if (sawOp) result else null
    }

    private fun parseInlineStyle(styleAttr: String?): Map<String, String> {
        if (styleAttr.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        styleAttr.split(';').forEach { decl ->
            val colon = decl.indexOf(':')
            if (colon <= 0) return@forEach
            val key = decl.substring(0, colon).trim().lowercase()
            val value = decl.substring(colon + 1)
                .replace("!important", "", ignoreCase = true)
                .trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun attr(parser: XmlPullParser, name: String): String? = parser.getAttributeValue(null, name)

    private fun attrFloat(parser: XmlPullParser, name: String, default: Float = 0f): Float =
        attr(parser, name)?.trim()?.toFloatOrNull() ?: default

    private fun readLimitedUtf8(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(MAX_BYTES + 1)
            var total = 0
            while (total < buf.size) {
                val read = stream.read(buf, total, buf.size - total)
                if (read <= 0) break
                total += read
            }
            if (total <= 0 || total > MAX_BYTES) return null
            String(buf, 0, total, Charsets.UTF_8)
        }
    }.getOrNull()

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        val raw = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment.orEmpty()
        return raw.substringAfterLast('/')
            .removeSuffix(".svg")
            .removeSuffix(".SVG")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Custom icon" }
    }

    private fun iconsDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    private fun writeIndex(dir: File, icons: List<CustomIcon>) {
        val arr = JSONArray()
        icons.forEach { icon ->
            arr.put(JSONObject().apply {
                put("id", icon.id)
                put("label", icon.label)
            })
        }
        File(dir, INDEX_FILE).writeText(arr.toString(), Charsets.UTF_8)
    }

    private class SvgDrawable(
        private val svg: ParsedSvg,
        @param:ColorInt private val tint: Int,
    ) : Drawable() {

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = tint
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = tint
        }
        private val compiled = svg.shapes.mapNotNull { shape ->
            val path = runCatching { PathParser.createPathFromPathData(shape.pathData) }.getOrNull() ?: return@mapNotNull null
            var strokeScale = 1f
            shape.transform?.let { values ->
                val arr = values.toFloatArray()
                val shapeMatrix = Matrix().apply { setValues(arr) }
                path.transform(shapeMatrix)
                val sx = hypot(arr[Matrix.MSCALE_X].toDouble(), arr[Matrix.MSKEW_Y].toDouble())
                val sy = hypot(arr[Matrix.MSKEW_X].toDouble(), arr[Matrix.MSCALE_Y].toDouble())
                val avg = ((sx + sy) / 2.0).toFloat()
                if (avg.isFinite() && avg > 0f) strokeScale = avg
            }
            if (shape.evenOdd) path.fillType = Path.FillType.EVEN_ODD
            Triple(shape, path, strokeScale)
        }
        private val matrix = Matrix()
        private val scratchPath = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val vw = svg.viewBox.width()
            val vh = svg.viewBox.height()
            val scale = minOf(b.width() / vw, b.height() / vh)
            val dx = b.left + (b.width() - vw * scale) / 2f - svg.viewBox.left * scale
            val dy = b.top + (b.height() - vh * scale) / 2f - svg.viewBox.top * scale
            matrix.reset()
            matrix.setScale(scale, scale)
            matrix.postTranslate(dx, dy)

            compiled.forEach { (shape, srcPath, strokeScale) ->
                scratchPath.reset()
                srcPath.transform(matrix, scratchPath)
                scratchPath.fillType = srcPath.fillType
                if (shape.fill) {
                    canvas.drawPath(scratchPath, fillPaint)
                }
                if (shape.stroke) {
                    strokePaint.strokeWidth = (shape.strokeWidth * strokeScale * scale).coerceAtLeast(1f)
                    canvas.drawPath(scratchPath, strokePaint)
                }
            }
        }

        override fun setAlpha(alpha: Int) {
            fillPaint.alpha = alpha
            strokePaint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            fillPaint.colorFilter = colorFilter
            strokePaint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
