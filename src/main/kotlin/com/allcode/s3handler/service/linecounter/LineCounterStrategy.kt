package com.allcode.s3handler.service.linecounter


import java.io.InputStream

interface LineCounterStrategy {
    fun countLines(inputStream: InputStream): Int
}