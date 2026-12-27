package com.example.core.pkg

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Parser binário para estruturas PARAM.SFO (\x00PSF).
 * Suporta entradas UTF-8 (0x0204 / 0x0004) e inteiros UINT32 (0x0404).
 */
object ParamSfoParser {

    val MAGIC = byteArrayOf(0x00, 0x50, 0x53, 0x46) // \0PSF

    fun findMagicOffset(buffer: ByteArray, length: Int = buffer.size): Int {
        if (length < 20) return -1
        val limit = length - 20
        for (i in 0..limit) {
            if (buffer[i] == MAGIC[0] &&
                buffer[i + 1] == MAGIC[1] &&
                buffer[i + 2] == MAGIC[2] &&
                buffer[i + 3] == MAGIC[3]
            ) {
                // Checa versão plausível do SFO (ex.: 0x00000101)
                val v0 = buffer[i + 4].toInt() and 0xFF
                val v1 = buffer[i + 5].toInt() and 0xFF
                val v2 = buffer[i + 6].toInt() and 0xFF
                val v3 = buffer[i + 7].toInt() and 0xFF
                if (v0 in 0..2 && v1 in 0..2 && v2 == 0 && v3 == 0) {
                    return i
                }
            }
        }
        return -1
    }

    fun parse(bytes: ByteArray, baseOffset: Int = 0): List<SfoEntry> {
        val available = bytes.size - baseOffset
        if (available < 20) return emptyList()

        return runCatching {
            val bb = ByteBuffer.wrap(bytes, baseOffset, available).order(ByteOrder.LITTLE_ENDIAN)
            val m0 = bb.get()
            val m1 = bb.get()
            val m2 = bb.get()
            val m3 = bb.get()
            if (m0 != MAGIC[0] || m1 != MAGIC[1] || m2 != MAGIC[2] || m3 != MAGIC[3]) {
                return emptyList()
            }

            bb.int // version
            val keyTableStart = bb.int
            val dataTableStart = bb.int
            val tableEntries = bb.int

            if (tableEntries <= 0 || tableEntries > 512) return emptyList()
            if (keyTableStart < 20 || dataTableStart < keyTableStart || dataTableStart >= available) {
                return emptyList()
            }

            val entries = mutableListOf<SfoEntry>()
            val headerEntryBase = 20

            for (idx in 0 until tableEntries) {
                val entryPos = headerEntryBase + idx * 16
                if (entryPos + 16 > available) break

                bb.position(baseOffset + entryPos)
                val keyOffset = bb.short.toInt() and 0xFFFF
                val dataFmt = bb.short.toInt() and 0xFFFF
                val dataLen = bb.int
                val dataMaxLen = bb.int
                val dataOffset = bb.int

                val absKeyStart = baseOffset + keyTableStart + keyOffset
                if (absKeyStart < baseOffset || absKeyStart >= bytes.size) continue
                val key = readNullTerminatedAscii(bytes, absKeyStart)
                if (key.isEmpty()) continue

                val absDataStart = baseOffset + dataTableStart + dataOffset
                if (absDataStart < baseOffset || absDataStart >= bytes.size) continue
                val safeLen = dataLen.coerceAtLeast(0).coerceAtMost(bytes.size - absDataStart)
                    .coerceAtMost(dataMaxLen.coerceAtLeast(safeClamp(bytes.size - absDataStart)))

                val (valueStr, fmtLabel) = when (dataFmt) {
                    0x0404 -> {
                        if (safeLen >= 4) {
                            val intVal = ByteBuffer.wrap(bytes, absDataStart, 4)
                                .order(ByteOrder.LITTLE_ENDIAN)
                                .int
                            String.format("0x%08X (%d)", intVal, intVal) to "UINT32"
                        } else {
                            "0" to "UINT32"
                        }
                    }
                    0x0204, 0x0004 -> {
                        val raw = String(bytes, absDataStart, safeLen, StandardCharsets.UTF_8)
                            .trimEnd('\u0000')
                            .replace("\n", " ")
                            .trim()
                        raw to "UTF-8"
                    }
                    else -> {
                        val preview = bytes.copyOfRange(
                            absDataStart,
                            (absDataStart + safeLen.coerceAtMost(16)).coerceAtMost(bytes.size)
                        ).joinToString(" ") { "%02X".format(it) }
                        preview to String.format("0x%04X", dataFmt)
                    }
                }

                entries.add(SfoEntry(key = key, value = valueStr, format = fmtLabel))
            }
            entries
        }.getOrDefault(emptyList())
    }

    private fun safeClamp(value: Int): Int = value.coerceAtLeast(0)

    private fun readNullTerminatedAscii(bytes: ByteArray, start: Int): String {
        var end = start
        while (end < bytes.size && bytes[end].toInt() != 0 && (end - start) < 128) {
            end++
        }
        return String(bytes, start, end - start, StandardCharsets.US_ASCII)
    }
}
