package com.allcode.s3handler

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class FileprocessorApplication

fun main(args: Array<String>) {
    runApplication<com.allcode.s3handler.FileprocessorApplication>(*args)
}
