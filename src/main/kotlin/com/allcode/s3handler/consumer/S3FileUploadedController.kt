package com.allcode.s3handler.consumer

import com.allcode.s3handler.dto.request.S3MessageDto
import com.allcode.s3handler.dto.request.SnsNotificationDto
import com.allcode.s3handler.service.SnsNotificationService
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.*
import org.springframework.http.HttpStatus

@RestController
@RequestMapping("/api/v1/sns")
class S3FileUploadedController(
    private val objectMapper: ObjectMapper,
    private val snsNotificationService: SnsNotificationService
) {
    private val logger = LoggerFactory.getLogger(S3FileUploadedController::class.java)

    @PostMapping("/notification/s3")
    @ResponseStatus(HttpStatus.CREATED)
    fun processNotification(@RequestBody notificationString: String) {
        logger.info("Received S3 notification v1.0.0:")
        logger.info(notificationString)

        try {
            val notificationDto = objectMapper.readValue(notificationString, SnsNotificationDto::class.java)

            if (notificationDto.type == "Notification") {
                logger.info("Received SNS notification: ${notificationDto.message}")
                val s3MessageDto = objectMapper.readValue(notificationDto.message, S3MessageDto::class.java)
                processS3Message(s3MessageDto)
                return
            }
        } catch (e: Exception) {
            logger.warn("Not an SNS event, trying as raw S3 event...")
        }

        try {
            val s3MessageDto = objectMapper.readValue(notificationString, S3MessageDto::class.java)
            processS3Message(s3MessageDto)
        } catch (e: Exception) {
            logger.error("Error processing S3 event: ${e.message}")
        }
    }

    private fun processS3Message(s3MessageDto: S3MessageDto) {
        if (s3MessageDto.records.isEmpty()) {
            logger.error("The records list must contain at least one record.")
            return
        }

        val record = s3MessageDto.records.first()
        val s3Object = record.s3.`object`

        logger.info("Processing S3 file upload: ${s3Object.key}, size: ${s3Object.size}")
        snsNotificationService.processS3UploadNotification(s3Object)
    }
}