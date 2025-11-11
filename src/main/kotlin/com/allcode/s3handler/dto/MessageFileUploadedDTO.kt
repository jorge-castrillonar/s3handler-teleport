package com.allcode.s3handler.dto

data class MessageFileUploadedDTO(
    val fileName: String,
    val vendorFromId: String,
    val vendorToId: String,
    val templateId: String,
    val checksum: String,
    val size: String,
    val createdBy: String,
    val s3Path: String,
    val extension: String,
    val s3Bucket: String,
    val selectedParams: List<SelectedParamsDTO>,
    val ftpId: String,
    val recordCounter: Int,
    val jobScheduleRuleId: String,
    val tenantId: String,
)