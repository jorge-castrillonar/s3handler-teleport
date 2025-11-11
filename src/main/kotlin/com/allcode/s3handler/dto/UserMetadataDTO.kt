package com.allcode.s3handler.dto

data class UserMetadataDTO(
    val template_id: String,
    val vendor_from_id: String,
    val vendor_to_id: String,
    val file_name: String,
    val selected_params: List<SelectedParamsDTO>,
    val checksum: String,
    val jobScheduleRuleId: String,
    val tenant_id: String,
    val created_by: String
)