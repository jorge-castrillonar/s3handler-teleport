package com.allcode.s3handler.controller.response

data class DownloadUrlResponse(
    val signedUrl: String,
    val originalFileName: String? = null
)
