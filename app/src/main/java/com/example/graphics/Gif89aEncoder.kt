package com.example.graphics

import com.example.data.model.AnimationFrame
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/**
 * Pure Kotlin offline GIF89a animated encoder tailored for pixel-art sprites.
 * Supports nearest-neighbor upscaling, transparency, looping, and per-frame delays.
 */
object Gif89aEncoder {

    fun encode(
        width: Int,
        height: Int,
        frames: List<AnimationFrame>,
        looping: Boolean = true,
        exportScale: Int = 6
    ): ByteArray {
        if (frames.isEmpty() || width <= 0 || height <= 0) return ByteArray(0)
        val scale = exportScale.coerceIn(1, 12)
        val outW = width * scale
        val outH = height * scale

        // Build global color table (index 0 reserved for transparency, up to 255 opaque colors)
        val freq = HashMap<Int, Int>()
        for (frame in frames) {
            if (frame.pixels.size != width * height) continue
            for (c in frame.pixels) {
                val a = (c ushr 24) and 0xFF
                if (a >= 128) {
                    val rgb = c and 0x00FFFFFF
                    freq[rgb] = (freq[rgb] ?: 0) + 1
                }
            }
        }
        val sortedColors = freq.entries
            .sortedByDescending { it.value }
            .take(255)
            .map { it.key }

        val colorToIndex = HashMap<Int, Int>(sortedColors.size * 2)
        sortedColors.forEachIndexed { idx, rgb -> colorToIndex[rgb] = idx + 1 }

        val tableEntries = 256 // fixed 8-bit global palette (simple, universally compatible)
        val gct = ByteArray(tableEntries * 3)
        sortedColors.forEachIndexed { idx, rgb ->
            val o = (idx + 1) * 3
            gct[o] = ((rgb ushr 16) and 0xFF).toByte()
            gct[o + 1] = ((rgb ushr 8) and 0xFF).toByte()
            gct[o + 2] = (rgb and 0xFF).toByte()
        }

        val out = ByteArrayOutputStream(frames.size * outW * outH / 2 + 1024)
        // Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        // Logical Screen Descriptor
        writeShort(out, outW)
        writeShort(out, outH)
        out.write(0xF7) // GCT flag=1, color res=7 (8 bits), sort=0, size=7 (256 colors)
        out.write(0x00) // Background color index (transparent)
        out.write(0x00) // Pixel aspect ratio
        out.write(gct)

        // Netscape 2.0 Application Extension for infinite looping
        if (looping) {
            out.write(0x21)
            out.write(0xFF)
            out.write(11)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(3)
            out.write(1)
            writeShort(out, 0) // 0 = loop forever
            out.write(0)
        }

        val nearestCache = HashMap<Int, Int>()
        fun mapColor(argb: Int): Int {
            val a = (argb ushr 24) and 0xFF
            if (a < 128) return 0
            val rgb = argb and 0x00FFFFFF
            colorToIndex[rgb]?.let { return it }
            nearestCache[rgb]?.let { return it }
            if (sortedColors.isEmpty()) return 0
            val r = (rgb ushr 16) and 0xFF
            val g = (rgb ushr 8) and 0xFF
            val b = rgb and 0xFF
            var bestIdx = 1
            var bestDist = Int.MAX_VALUE
            for (i in sortedColors.indices) {
                val c = sortedColors[i]
                val dr = r - ((c ushr 16) and 0xFF)
                val dg = g - ((c ushr 8) and 0xFF)
                val db = b - (c and 0xFF)
                val d = abs(dr) * 2 + abs(dg) * 3 + abs(db)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i + 1
                }
            }
            nearestCache[rgb] = bestIdx
            return bestIdx
        }

        for (frame in frames) {
            val delayCs = (frame.durationMs / 10).coerceIn(2, 6000)
            // Graphic Control Extension (dispose = restore to background so transparent pixels clear cleanly)
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x09) // disposal=2 (restore bg), user input=0, transparent flag=1
            writeShort(out, delayCs)
            out.write(0x00) // transparent index = 0
            out.write(0x00)

            // Image Descriptor
            out.write(0x2C)
            writeShort(out, 0)
            writeShort(out, 0)
            writeShort(out, outW)
            writeShort(out, outH)
            out.write(0x00) // No local color table

            val indices = ByteArray(outW * outH)
            val src = if (frame.pixels.size == width * height) frame.pixels else IntArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = mapColor(src[y * width + x]).toByte()
                    val baseY = y * scale
                    val baseX = x * scale
                    for (sy in 0 until scale) {
                        val row = (baseY + sy) * outW
                        for (sx in 0 until scale) {
                            indices[row + baseX + sx] = idx
                        }
                    }
                }
            }

            // LZW Image Data (min code size = 8)
            val minCodeSize = 8
            out.write(minCodeSize)
            writeLzwSubBlocks(out, indices, minCodeSize)
            out.write(0x00) // Block terminator
        }

        // Trailer
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun writeShort(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    /** Standard GIF variable-length LZW compression with clear codes so files stay tiny and valid everywhere. */
    private fun writeLzwSubBlocks(out: ByteArrayOutputStream, indices: ByteArray, minCodeSize: Int) {
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1
        val maxCodeLimit = 4096

        val subBlock = ByteArrayOutputStream(256)
        var bitBuffer = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (subBlock.size() > 0) {
                out.write(subBlock.size())
                subBlock.writeTo(out)
                subBlock.reset()
            }
        }

        fun emitCode(code: Int) {
            bitBuffer = bitBuffer or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                subBlock.write(bitBuffer and 0xFF)
                bitBuffer = bitBuffer ushr 8
                bitCount -= 8
                if (subBlock.size() == 254) flushSubBlock()
            }
        }

        val dict = HashMap<Int, Int>(4096)
        emitCode(clearCode)

        if (indices.isNotEmpty()) {
            var prefix = indices[0].toInt() and 0xFF
            for (i in 1 until indices.size) {
                val k = indices[i].toInt() and 0xFF
                val key = (prefix shl 8) or k
                val found = dict[key]
                if (found != null) {
                    prefix = found
                } else {
                    emitCode(prefix)
                    if (nextCode < maxCodeLimit) {
                        dict[key] = nextCode++
                        if (nextCode > (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                    } else {
                        emitCode(clearCode)
                        dict.clear()
                        codeSize = minCodeSize + 1
                        nextCode = eofCode + 1
                    }
                    prefix = k
                }
            }
            emitCode(prefix)
        }

        emitCode(eofCode)
        if (bitCount > 0) {
            subBlock.write(bitBuffer and 0xFF)
        }
        flushSubBlock()
    }
}
