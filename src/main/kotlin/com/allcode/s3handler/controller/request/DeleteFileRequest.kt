package com.allcode.s3handler.controller.request

data class DeleteFileRequest(val fileKey: String, val clientId: Long)
