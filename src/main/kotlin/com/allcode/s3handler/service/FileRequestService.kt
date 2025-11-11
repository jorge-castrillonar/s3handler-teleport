package com.allcode.s3handler.service

import com.amazonaws.services.s3.AmazonS3
import com.amazonaws.services.s3.model.GetObjectRequest
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jms.core.JmsTemplate
import org.springframework.stereotype.Service
import java.io.*
import java.time.Instant

@Service
class FileRequestService {

    @Autowired
    private lateinit var s3client: AmazonS3

    @Value("\${AWS_S3_BUCKET}")
    private lateinit var s3Bucket: String

    fun downloadTemporalFile(fileKey: String, campaignId: Long?): File {
        /** Read the file from S3 */
        val storedObject = s3client.getObject(GetObjectRequest(s3Bucket, fileKey))
        val tempFileId = if (campaignId !== null) {
            campaignId
        } else {
            Instant.now().toEpochMilli()
        }
        val file = File("files", "${tempFileId}.cvs.temp")

        /* Ensure the main folder exists */
        if (!file.parentFile.exists() && !file.parentFile.mkdirs()) {
            throw Exception("Unable to create temp file: ${file.parentFile}")
        }

        val outputStream = FileOutputStream(file)
        try {
            outputStream.write(storedObject.objectContent.readAllBytes())
        } catch (e: Exception) {
            throw Exception("Error downloading file: ${e.message}")
        } finally {
            storedObject?.close()
            outputStream.close()
        }
        return file
    }
}
