package com.allcode.s3handler.controller.request
data class UploadUrlRequest(var fileType: String, var fileName: String){
    var fileBasePath: String? = null
    var publicFile: Boolean? = false
    var checksum: String? = null
    var userMetadata: List<MetadataEntry>? = null
}
data class MetadataEntry(
    val key: String,
    val value: String
)