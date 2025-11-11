package com.allcode.s3handler.dto

data class FileUploadedDto(
    val fileName: String?,
    val extension: String?,
    val type: Int?,
    val size: Long?,
    val checksum: String?,
    val s3Bucket: String?,
    val s3Path: String?,
    val createdBy: String?,
    val vendorId: String?,
    val vendorName: String?,
    val templateId: String?,
    val templateName: String?
)

