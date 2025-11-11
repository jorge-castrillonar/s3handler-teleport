package com.allcode.s3handler.dto.request

import com.fasterxml.jackson.annotation.JsonProperty

data class SnsNotificationDto(
    @JsonProperty("Type")
    val type: String,

    @JsonProperty("MessageId")
    val messageId: String,

    @JsonProperty("TopicArn")
    val topicArn: String,

    @JsonProperty("Subject")
    val subject: String,

    @JsonProperty("Message")
    val message: String,

    @JsonProperty("Timestamp")
    val timestamp: String,

    @JsonProperty("SignatureVersion")
    val signatureVersion: String,

    @JsonProperty("Signature")
    val signature: String,

    @JsonProperty("SigningCertURL")
    val signingCertUrl: String,

    @JsonProperty("UnsubscribeURL")
    val unsubscribeUrl: String
)