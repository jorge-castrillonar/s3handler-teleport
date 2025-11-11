package com.allcode.s3handler.service

import com.allcode.s3handler.dto.MessageFileUploadedDTO
import com.allcode.s3handler.dto.SelectedParamsDTO
import com.allcode.s3handler.dto.UserMetadataDTO
import com.allcode.s3handler.dto.request.S3ObjectDto
import com.allcode.s3handler.message.FileUploadProducer

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URLEncoder
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.springframework.beans.factory.annotation.Value

@Service
class SnsNotificationService(
    private val s3Service: S3Service,
    private val fileUploadProducer: FileUploadProducer,
    private val objectMapper: ObjectMapper
) {
    @Value("\${AWS_S3_PUBLIC_BUCKET}")
    lateinit var publicS3Bucket: String

    @Value("\${FILE_UPLOADED}")
    private lateinit var fileUploadedQueue: String

    companion object {
        private val logger = LoggerFactory.getLogger(SnsNotificationService::class.java)
    }

    fun encodeFileName(fileName: String): String {
        return URLEncoder.encode(fileName, StandardCharsets.UTF_8.toString())
    }

    fun processS3UploadNotification(s3ObjectDto: S3ObjectDto) {
        var vendorId:String? = null
        var templateId:String? = null
        var fileName:String? = null
        var tenantId:String? = null

        if (s3ObjectDto.key.isNullOrEmpty()) {
            throw IllegalArgumentException("s3MessageDto.key is null or empty")
        }

        val encodeFileName:String = encodeFileName(s3ObjectDto.key)
        println("original file name ${s3ObjectDto.key}")
        println("encoded filename $encodeFileName")

        val decodedKey = URLDecoder.decode(s3ObjectDto.key, StandardCharsets.UTF_8.toString())
        val s3metadata = s3Service.getFileMetadata(publicS3Bucket, decodedKey)
        logger.info("$s3metadata")

        val userMetadata = s3MetadataToUserMetadata(s3metadata)

        val vendorFromId = userMetadata.vendor_from_id
        templateId = userMetadata.template_id
        tenantId = userMetadata.tenant_id

        fileName = userMetadata.file_name.takeIf { it.isNotBlank() } ?: s3ObjectDto.key.substringAfterLast("/")



        val fileUploaded = MessageFileUploadedDTO(
            fileName = fileName,
            size = s3metadata.fileSize.toString(),
            extension = s3metadata.originalFileName.toString().substringAfterLast('.', "") ?: "",
            checksum = userMetadata.checksum,
            createdBy = userMetadata.created_by,
            vendorFromId = vendorFromId,
            vendorToId = userMetadata.vendor_to_id,
            templateId = templateId,
            s3Path = s3ObjectDto.key,
            s3Bucket = publicS3Bucket,
            selectedParams = userMetadata.selected_params,
            ftpId = "",
            recordCounter = s3Service.getObjectTotalLines(publicS3Bucket, decodedKey),
            jobScheduleRuleId = userMetadata.jobScheduleRuleId,
            tenantId = tenantId,
        )

        logger.info("EARTH - Before Send Message FileUploaded details: $fileUploaded")
        val jsonMessage: String = objectMapper.writeValueAsString(fileUploaded)

        fileUploadProducer.sendMessage(fileUploadedQueue, jsonMessage)
        logger.info("Send success")
    }

    fun s3MetadataToUserMetadata(s3metadata: S3FileMetadata): UserMetadataDTO {
        val objectMapper = jacksonObjectMapper()

        val paramsJson = s3metadata.metadata["params"].takeIf { !it.isNullOrEmpty() }
            ?: s3metadata.metadata["automation.selectedparams"].orEmpty()

        logger.info("Raw params metadata: $paramsJson")

        val selectedParams: List<SelectedParamsDTO> = try {
            if (paramsJson.isEmpty()) {
                emptyList()
            } else {
                val parsedMap: Map<String, String> = objectMapper.readValue(
                    paramsJson,
                    object : TypeReference<Map<String, String>>() {}
                )
                parsedMap.map { (key, value) -> SelectedParamsDTO(key, value) }
            }
        } catch (e: Exception) {
            logger.error("Error parsing selectedParams from metadata: ${e.message}")
            emptyList()
        }

        // Obtener el nombre original del archivo, con prioridad en 'original_filename'
        val originalFileName = s3metadata.metadata["original_filename"]
            ?: s3metadata.metadata["file_name"]
            ?: ""

        val createdByStr = s3metadata.metadata["created_by"]
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: s3metadata.metadata["automation.createdby"]
                ?.trim()
            ?: ""

        return UserMetadataDTO(
            template_id = s3metadata.metadata["template_id"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["automation.templateid"]
                ?: "",
            vendor_from_id = s3metadata.metadata["vendor_from_id"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["vendor_id"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["automation.vendorfromid"]
                ?: "",
            vendor_to_id = s3metadata.metadata["vendor_to_id"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["automation.vendortoid"]
                ?: "",
            file_name = originalFileName,
            selected_params = selectedParams,
            checksum = s3metadata.metadata["checksum"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["sha256sum"]
                ?: "",
            jobScheduleRuleId = s3metadata.metadata["automation.jobscheduleruleid"]?: "",
            tenant_id = s3metadata.metadata["tenant_id"]?.takeIf { it.isNotBlank() }
                ?: s3metadata.metadata["automation.tenantid"]
                ?: "",
            created_by = createdByStr
        )
    }

}