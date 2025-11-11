package com.allcode.s3handler.controller

import com.allcode.s3handler.controller.request.DeleteFileRequest
import com.allcode.s3handler.controller.request.DownloadFileRequest
import com.allcode.s3handler.controller.request.UploadFileRequest
import com.allcode.s3handler.controller.request.UploadUrlRequest
import com.allcode.s3handler.controller.response.GenericResponse
import com.allcode.s3handler.controller.response.UploadUrlResponse
import com.allcode.s3handler.controller.response.DownloadUrlResponse
import com.allcode.s3handler.service.S3Service
import com.allcode.s3handler.service.SnsNotificationService
import com.amazonaws.services.s3.model.Tag
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException

data class DownloadUrlRequest(
    val bucket: String,
    val filePath: String
)

@RestController
@RequestMapping("/")
class FileController {

    @Autowired
    lateinit var s3Service: S3Service

    @Autowired
    lateinit var snsNotificationService: SnsNotificationService

    @Value("\${AWS_S3_BUCKET}")
    private lateinit var bucketName: String

    companion object{
        private val logger = LoggerFactory.getLogger(FileController::class.java)
    }


    @GetMapping("/file/user-metadata")
    fun getFileMetadata(@RequestParam fileName: String): ResponseEntity<Any> {
        logger.info("Fetching metadata for file: $fileName")

        val metadata = s3Service.getFileMetadata(bucketName, fileName)

        return if (metadata != null) {
            val userMetadata = snsNotificationService.s3MetadataToUserMetadata(metadata)
            logger.info("User Metadata for file $fileName: $userMetadata")

            ResponseEntity.ok(userMetadata)
        } else {
            ResponseEntity.status(404).body("Metadata not found for file: $fileName")
        }
    }

    @GetMapping("/file/tag")
    fun getFileTags(@RequestParam("fileName") fileName: String): ResponseEntity<List<Tag>> {
        return try {
            val tags: MutableList<Tag>? = s3Service.getFileTags(fileName)
            ResponseEntity.ok(tags)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(null)
        }
    }

    @PostMapping("/upload", consumes = ["multipart/form-data"])
    fun uploadFile(@RequestPart(value = "file") file: MultipartFile, @RequestPart("uploadRequest") request: UploadFileRequest): GenericResponse {
        return GenericResponse(this.s3Service.uploadFile(request.fileBaseKey, request.contentType, file))
    }

    @PostMapping("/upload/file", consumes = ["multipart/form-data"])
    fun uploadForUrl(@RequestPart(value = "file") file: MultipartFile, @RequestPart("uploadRequest") request: UploadFileRequest): GenericResponse {
        this.s3Service.uploadFile(request.fileBaseKey, request.contentType, file)
        return GenericResponse(this.s3Service.getPresignedUrl(request.fileBaseKey).toString())
    }

    @PostMapping("/upload/url")
    fun uploadFile(@RequestBody request: UploadUrlRequest): UploadUrlResponse {
        try {
            logger.info("Uploading file " + request.fileName )
            return UploadUrlResponse(s3Service.getSignedUrl(request).toString())
        }
        catch ( e: Exception ) {
            e.printStackTrace()
            throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, e.message)
        }
    }

    @PostMapping("/download/url")
    fun downloadFile(@RequestBody request: DownloadUrlRequest): DownloadUrlResponse {
        try {
            logger.info("Generating signed download URL for file: ${request.filePath} in bucket: ${request.bucket}")
            val (url, originalFileName) = s3Service.getDownloadSignedUrlWithOriginalName(request.bucket, request.filePath)
            logger.info("Generated signed URL: $url with original filename: $originalFileName")
            return DownloadUrlResponse(url.toString(), originalFileName)
        } catch (e: Exception) {
            e.printStackTrace()
            throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, e.message)
        }
    }

    @PostMapping("/url")
    fun getStoredUrl(@RequestBody basePath:String): String {
        return this.s3Service.getPublicUrl(basePath)
    }

    @PostMapping("/file/public-url")
    fun getPublicFileUrl(@RequestBody basePath:String): UploadUrlResponse {
        return UploadUrlResponse(this.s3Service.getPublicUrl(basePath))
    }

    @PostMapping("/download")
    fun getDownloadUrl(@RequestBody request: DownloadFileRequest): GenericResponse {
        return GenericResponse(this.s3Service.getPresignedUrl(request.fileKey).toString())
    }

    @PostMapping("/upload/delete")
    fun deleteFile(@RequestBody request: DeleteFileRequest): Boolean {
        return s3Service.deleteFile(request.fileKey)
    }
}
