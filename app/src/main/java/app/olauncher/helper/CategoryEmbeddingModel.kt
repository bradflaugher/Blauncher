package app.olauncher.helper

import app.olauncher.data.AppCategory
import java.io.BufferedInputStream
import java.io.DataInputStream
import kotlin.math.sqrt

/**
 * Compact on-device semantic embedding model for automatic app categorization.
 *
 * Loads a quantized 24-dimensional WordPiece embedding table (`category_embeddings.bin`, distilled
 * offline from `minishlab/potion-base-8M` under the MIT license) from the app's classpath
 * resources. Runs 100% locally in pure Kotlin with no network access or native runtime.
 */
object CategoryEmbeddingModel {
    private const val RESOURCE_PATH = "/app/olauncher/category_embeddings.bin"
    private const val MAGIC = 0x424C4D42 // "BLMB"
    private const val VERSION = 1
    private const val LABEL_WEIGHT = 2.0f
    private const val PACKAGE_WEIGHT = 1.0f

    private val EXCLUDED_WORDS = setOf(
        "com", "org", "net", "io", "co", "app", "apps", "android", "mobile", "client",
        "free", "pro", "lite", "plus", "beta", "alpha", "dev", "debug", "release",
        "example", "sample", "test", "demo", "inc", "llc", "ltd", "corp", "www",
        "http", "https", "html", "the", "of", "and", "in", "to", "for", "on", "with",
        "by", "at", "from", "an", "as", "is", "it", "my", "your", "our",
    )

    private val CAMEL_SPLIT = Regex("([a-z])([A-Z])")
    private val WORD_PATTERN = Regex("[a-z]{2,}")

    private class LoadedModel(
        val dims: Int,
        val maxScale: Float,
        val prototypes: Map<String, FloatArray>,
        val tokenIndex: HashMap<String, Int>,
        val vectorBlock: ByteArray,
    ) {
        val stride: Int = 1 + dims

        fun accumulateToken(acc: FloatArray, index: Int, weight: Float) {
            val base = index * stride
            val scaleByte = vectorBlock[base].toInt() and 0xFF
            val factor = (scaleByte / 255.0f) * maxScale * (weight / 127.0f)
            val vecOffset = base + 1
            for (d in 0 until dims) {
                acc[d] += vectorBlock[vecOffset + d] * factor
            }
        }

        fun wordPiece(word: String): IntArray? {
            tokenIndex[word]?.let { return intArrayOf(it) }
            val result = ArrayList<Int>(4)
            var start = 0
            var maxPieceLen = 0
            val len = word.length
            while (start < len) {
                var end = len
                var found = -1
                while (end > start) {
                    val piece = if (start == 0) word.substring(start, end)
                    else "##" + word.substring(start, end)
                    val idx = tokenIndex[piece]
                    if (idx != null) {
                        found = idx
                        break
                    }
                    end--
                }
                if (found < 0) return null
                maxPieceLen = maxOf(maxPieceLen, end - start)
                result.add(found)
                start = end
            }
            // Ignore words that only split into single-letter fragments (e.g., random strings like "zzz").
            if (maxPieceLen < 2) return null
            return IntArray(result.size) { result[it] }
        }
    }

    private val model: LoadedModel? by lazy { load() }

    /** Embeds arbitrary [text] into a unit-normalized vector, or null if no tokens match. */
    fun embed(text: String): FloatArray? {
        val loaded = model ?: return null
        val acc = FloatArray(loaded.dims)
        val count = accumulateText(loaded, acc, text, 1.0f)
        if (count == 0) return null
        return normalizeInPlace(acc)
    }

    /** Embeds an app from its visible [label] (weighted higher) and [packageName]. */
    fun embedApp(packageName: String, label: String): FloatArray? {
        val loaded = model ?: return null
        val acc = FloatArray(loaded.dims)
        var count = 0
        count += accumulateText(loaded, acc, label, LABEL_WEIGHT)
        count += accumulateText(loaded, acc, packageName, PACKAGE_WEIGHT)
        if (count == 0) return null
        return normalizeInPlace(acc)
    }

    /**
     * Cosine similarity between the embedded app and each category in [candidates]. Empty when
     * neither [label] nor [packageName] contains recognizable tokens.
     */
    fun scores(
        packageName: String,
        label: String,
        candidates: List<AppCategory> = AppCategory.entries,
    ): Map<AppCategory, Float> {
        val loaded = model ?: return emptyMap()
        val appVec = embedApp(packageName, label) ?: return emptyMap()
        val result = LinkedHashMap<AppCategory, Float>(candidates.size)
        for (category in candidates) {
            val proto = prototypeFor(loaded, category) ?: continue
            result[category] = dot(appVec, proto)
        }
        return result
    }

    /** Best matching category in [candidates] by embedding similarity, or [fallback] if opaque. */
    fun bestCategory(
        packageName: String,
        label: String,
        candidates: List<AppCategory> = AppCategory.entries,
        fallback: AppCategory = AppCategory.TOOLS,
    ): AppCategory = scores(packageName, label, candidates)
        .maxByOrNull { it.value }
        ?.key
        ?: candidates.firstOrNull { it == fallback }
        ?: candidates.firstOrNull()
        ?: fallback

    private fun prototypeFor(loaded: LoadedModel, category: AppCategory): FloatArray? {
        loaded.prototypes[category.name]?.let { return it }
        return embed(category.displayName)
    }

    private fun accumulateText(
        loaded: LoadedModel,
        acc: FloatArray,
        text: String,
        weight: Float,
    ): Int {
        if (text.isBlank()) return 0
        val spaced = CAMEL_SPLIT.replace(text, "$1 $2").lowercase()
        var matchedWords = 0
        for (match in WORD_PATTERN.findAll(spaced)) {
            val word = match.value
            if (word in EXCLUDED_WORDS) continue
            val pieces = loaded.wordPiece(word) ?: continue
            val pieceWeight = weight / pieces.size
            for (idx in pieces) {
                loaded.accumulateToken(acc, idx, pieceWeight)
            }
            matchedWords++
        }
        return matchedWords
    }

    private fun normalizeInPlace(vec: FloatArray): FloatArray? {
        var sumSq = 0.0f
        for (v in vec) sumSq += v * v
        if (sumSq < 1e-12f) return null
        val invNorm = 1.0f / sqrt(sumSq)
        for (i in vec.indices) vec[i] *= invNorm
        return vec
    }

    private fun dot(a: FloatArray, b: FloatArray): Float {
        var sum = 0.0f
        for (i in a.indices) sum += a[i] * b[i]
        return sum
    }

    private fun load(): LoadedModel? {
        val stream = CategoryEmbeddingModel::class.java.getResourceAsStream(RESOURCE_PATH)
            ?: return null
        return runCatching {
            DataInputStream(BufferedInputStream(stream)).use { input ->
                if (input.readInt() != MAGIC) return null
                if (input.readUnsignedByte() != VERSION) return null
                val dims = input.readUnsignedByte()
                val numCategories = input.readUnsignedShort()
                val numTokens = input.readInt()
                val maxScale = input.readFloat()

                val prototypes = LinkedHashMap<String, FloatArray>(numCategories)
                repeat(numCategories) {
                    val nameLen = input.readUnsignedShort()
                    val nameBytes = ByteArray(nameLen)
                    input.readFully(nameBytes)
                    val name = String(nameBytes, Charsets.UTF_8)
                    val vec = FloatArray(dims) { input.readFloat() }
                    prototypes[name] = vec
                }

                val tokenIndex = HashMap<String, Int>((numTokens * 4) / 3 + 1)
                repeat(numTokens) { index ->
                    val tokenLen = input.readUnsignedByte()
                    val tokenBytes = ByteArray(tokenLen)
                    input.readFully(tokenBytes)
                    tokenIndex[String(tokenBytes, Charsets.US_ASCII)] = index
                }

                val vectorBlock = ByteArray(numTokens * (1 + dims))
                input.readFully(vectorBlock)
                LoadedModel(
                    dims = dims,
                    maxScale = maxScale,
                    prototypes = prototypes,
                    tokenIndex = tokenIndex,
                    vectorBlock = vectorBlock,
                )
            }
        }.getOrNull()
    }
}
