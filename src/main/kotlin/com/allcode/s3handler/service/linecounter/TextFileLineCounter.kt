package com.allcode.s3handler.service.linecounter

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.text.Charsets.UTF_8

class TextFileLineCounter : LineCounterStrategy {
    override fun countLines(inputStream: InputStream): Int {
        BufferedReader(InputStreamReader(inputStream, UTF_8)).use { reader ->
            var total = 0
            var isFirstLine = true
            while (true) {
                val raw = reader.readLine() ?: break
                val line = if (isFirstLine && raw.isNotEmpty() && raw[0] == '\uFEFF') raw.substring(1) else raw
                isFirstLine = false

                if (line.isBlank()) continue
                total++
            }
            return total
        }
    }
}
