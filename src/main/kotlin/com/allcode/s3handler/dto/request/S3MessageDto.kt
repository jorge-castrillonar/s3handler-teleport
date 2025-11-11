package com.allcode.s3handler.dto.request

import com.fasterxml.jackson.annotation.JsonProperty

data class S3MessageDto(
    @JsonProperty("Records")
    val records: List<S3RecordDto>
)

data class S3RecordDto(
    @JsonProperty("eventVersion")
    val eventVersion: String,

    @JsonProperty("eventSource")
    val eventSource: String,

    @JsonProperty("awsRegion")
    val awsRegion: String,

    @JsonProperty("eventTime")
    val eventTime: String,

    @JsonProperty("eventName")
    val eventName: String,

    @JsonProperty("userIdentity")
    val userIdentity: UserIdentityDto,

    @JsonProperty("requestParameters")
    val requestParameters: RequestParametersDto,

    @JsonProperty("responseElements")
    val responseElements: ResponseElementsDto,

    @JsonProperty("s3")
    val s3: S3Dto
)

data class UserIdentityDto(
    @JsonProperty("principalId")
    val principalId: String
)

data class RequestParametersDto(
    @JsonProperty("sourceIPAddress")
    val sourceIPAddress: String
)

data class ResponseElementsDto(
    @JsonProperty("x-amz-request-id")
    val requestId: String,

    @JsonProperty("x-amz-id-2")
    val amzId2: String
)

data class S3Dto(
    @JsonProperty("s3SchemaVersion")
    val s3SchemaVersion: String,

    @JsonProperty("configurationId")
    val configurationId: String,

    @JsonProperty("bucket")
    val bucket: BucketDto,

    @JsonProperty("object")
    val `object`: S3ObjectDto
)

data class BucketDto(
    @JsonProperty("name")
    val name: String,

    @JsonProperty("ownerIdentity")
    val ownerIdentity: OwnerIdentityDto,

    @JsonProperty("arn")
    val arn: String
)

data class OwnerIdentityDto(
    @JsonProperty("principalId")
    val principalId: String
)

data class S3ObjectDto(
    @JsonProperty("key")
    val key: String?,

    @JsonProperty("size")
    val size: Long?,

    @JsonProperty("eTag")
    val eTag: String,

    @JsonProperty("sequencer")
    val sequencer: String
)