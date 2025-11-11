package com.allcode.s3handler.service.linecounter

class LineCounterContext {
    fun getStrategyForKey(key: String): LineCounterStrategy {
        return when {
            key.endsWith(".xlsx", ignoreCase = true) -> {
                println("Using ExcelLineCounter for file: $key")
                ExcelLineCounter()
            }
            key.endsWith(".csv", ignoreCase = true) -> {
                println("Using TextFileLineCounter for file: $key")
                CsvLineCounter()
            }
            key.endsWith(".txt", ignoreCase = true) -> {
                println("Using TextFileLineCounter for file: $key")
                TextFileLineCounter()
            }
            else -> {
                println("Unsupported file type for file: $key")
                throw IllegalArgumentException("Unsupported file type: $key")
            }
        }
    }
}
