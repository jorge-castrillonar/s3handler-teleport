package com.allcode.s3handler.service.linecounter

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.text.Charsets.UTF_8

class CsvLineCounter : LineCounterStrategy {

    override fun countLines(inputStream: InputStream): Int {
        BufferedReader(InputStreamReader(inputStream, UTF_8)).use { reader ->
            var count = 0
            var headerSkipped = false
            var recordBuffer = StringBuilder()
            var inQuotes = false
            var isFirstPhysicalLine = true

            fun removeBOMIfFirstLine(s: String): String {
                return if (isFirstPhysicalLine && s.isNotEmpty() && s[0] == '\uFEFF') s.substring(1) else s
            }

            fun appendLine(line: String) {
                if (recordBuffer.isNotEmpty()) recordBuffer.append('\n')
                recordBuffer.append(line)
            }

            fun recordIsComplete(rec: CharSequence): Boolean {
                var inQ = false
                var i = 0
                while (i < rec.length) {
                    val ch = rec[i]
                    if (ch == '"') {
                        if (i + 1 < rec.length && rec[i + 1] == '"') {
                            i += 2
                            continue
                        }
                        inQ = !inQ
                    }
                    i++
                }
                return !inQ
            }

            fun parseFields(rec: CharSequence): List<String> {
                val fields = mutableListOf<String>()
                val sb = StringBuilder()
                var i = 0
                var inQ = false

                while (i < rec.length) {
                    val ch = rec[i]
                    when {
                        ch == '"' -> {
                            if (inQ && i + 1 < rec.length && rec[i + 1] == '"') {
                                sb.append('"')
                                i += 2
                                continue
                            }
                            inQ = !inQ
                            i++
                        }
                        ch == ',' && !inQ -> {
                            fields.add(sb.toString().trim())
                            sb.setLength(0)
                            i++
                        }
                        else -> {
                            sb.append(ch)
                            i++
                        }
                    }
                }
                fields.add(sb.toString().trim())
                return fields
            }

            fun isRecordCompletelyEmpty(rec: CharSequence): Boolean {
                val fields = parseFields(rec)
                return fields.all { it.isEmpty() }
            }

            while (true) {
                val rawLine = reader.readLine() ?: break
                val line = removeBOMIfFirstLine(rawLine)
                isFirstPhysicalLine = false

                appendLine(line)
                if (!recordIsComplete(recordBuffer)) continue

                val record = recordBuffer.toString().trim()
                recordBuffer = StringBuilder()

                if (record.isEmpty() || isRecordCompletelyEmpty(record)) {
                    continue
                }

                if (!headerSkipped) {
                    headerSkipped = true
                    continue
                }

                count++
            }

            if (recordBuffer.isNotEmpty() && recordIsComplete(recordBuffer)) {
                val record = recordBuffer.toString().trim()
                if (record.isNotEmpty() && !isRecordCompletelyEmpty(record)) {
                    if (headerSkipped) count++ else headerSkipped = true
                }
            }

            return count
        }
    }
}
