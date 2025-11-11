package com.allcode.s3handler.dto

import com.fasterxml.jackson.annotation.JsonProperty
import java.io.Serializable

data class SelectedParamsDTO(
    @JsonProperty("key") val key: String,
    @JsonProperty("value") val value: String
): Serializable
