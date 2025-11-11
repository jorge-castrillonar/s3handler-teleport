package com.allcode.s3handler.service

import com.allcode.s3handler.configuration.AWSS3Configuration
import com.allcode.s3handler.controller.request.UploadUrlRequest
import com.allcode.s3handler.service.linecounter.LineCounterContext
import com.amazonaws.HttpMethod
import com.amazonaws.services.s3.model.DeleteObjectRequest
import com.amazonaws.services.s3.model.GeneratePresignedUrlRequest
import com.amazonaws.services.s3.model.GetObjectTaggingRequest
import com.amazonaws.services.s3.model.ObjectMetadata
import software.amazon.awssdk.services.s3.model.HeadObjectRequest
import software.amazon.awssdk.services.s3.model.S3Exception
import org.joda.time.DateTime
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.lang.Exception
import java.net.URL
import java.util.*
import java.util.UUID

data class S3FileMetadata(
    val originalFileName: String?,
    val fileSize: Long?,
    val contentType: String?,
    val metadata: Map<String, String> // Metadatos adicionales de S3
)

@Service
class S3Service {
    @Autowired
    private lateinit var amazonS3: AWSS3Configuration

    @Value("\${AWS_S3_BUCKET}")
    lateinit var s3Bucket: String

    @Value("\${AWS_S3_PUBLIC_BUCKET}")
    lateinit var publicS3Bucket: String

    @Value("\${AWS_SIGNED_URL_VALIDITY}")
    private val signedUrlValidity: Int = 0

    @Value("\${AWS_BASE_UPLOAD_FOLDER}")
    lateinit var baseFolder: String

    companion object {
        private val logger = LoggerFactory.getLogger(S3Service::class.java)
    }

    fun uploadFile(fileName: String, contentType: String, file: MultipartFile): String {
        val objectMetadata = ObjectMetadata()
        objectMetadata.contentType = contentType
        objectMetadata.contentLength = file.size
        amazonS3.s3Client().putObject(s3Bucket, fileName, file.inputStream, objectMetadata)
        return amazonS3.s3Client().getUrl(s3Bucket, fileName).path
    }

    fun getObjectTotalLines(bucketName: String, key: String): Int{
        return try {
            val s3Object = amazonS3.s3Client().getObject(bucketName, key)
            val inputStream = s3Object.objectContent

            val counterStrategy = LineCounterContext().getStrategyForKey(key)
            counterStrategy.countLines(inputStream)
        } catch (ex: Exception) {
            println("Failed to count lines for file '$key': ${ex.message} check if is a valid extension: ${key}")
            0
        }
    }

    fun getPresignedUrl(fileName: String): URL {
        val generatePresignedUrlRequest = GeneratePresignedUrlRequest(s3Bucket, fileName)
        generatePresignedUrlRequest.method = HttpMethod.GET
        generatePresignedUrlRequest.expiration = DateTime().plusSeconds(signedUrlValidity).toDate()
        return amazonS3.s3Client().generatePresignedUrl(generatePresignedUrlRequest)
    }

    fun getBucket(request: UploadUrlRequest):String{
        request.publicFile?.let { if(it) { return publicS3Bucket } }
        return s3Bucket
    }

    private fun generateUniqueFileId(): String {
        return UUID.randomUUID().toString()
    }

    fun getSignedUrl(request: UploadUrlRequest): URL {
        logger.info("S3Service getSignedUrl - request: $request")
        var basePath = request.fileBasePath?.trim()?.removePrefix("/")?.removeSuffix("/") ?: baseFolder
        basePath = basePath.trim().removePrefix("/").removeSuffix("/") + "/"

        // Generar ID único para el archivo
        val fileId = generateUniqueFileId()
        val originalFileName = request.fileName
        val fileExtension = originalFileName.substringAfterLast('.', "")
        val uniqueFileName = if (fileExtension.isNotEmpty()) "$fileId.$fileExtension" else fileId

        var objectKey = "$basePath$uniqueFileName".replace("//", "/")
        objectKey = objectKey.removePrefix("$s3Bucket/")
        objectKey = objectKey.removePrefix("/")

        logger.info("S3Service getSignedUrl - Original fileName: $originalFileName")
        logger.info("S3Service getSignedUrl - Generated unique fileName: $uniqueFileName")
        logger.info("S3Service getSignedUrl - Bucket: ${getBucket(request)}, ObjectKey: $objectKey")
        logger.info("S3Service getSignedUrl - request.fileType ${request.fileType}")
        logger.info("S3Service getSignedUrl - request.checksum ${request.checksum}")

        val generatePresignedUrlRequest = GeneratePresignedUrlRequest(publicS3Bucket, objectKey)
            .withMethod(HttpMethod.PUT)
            .withExpiration(DateTime().plusMinutes(15).toDate()) // 15 min
            .withContentType(request.fileType)

        generatePresignedUrlRequest.addRequestParameter("x-amz-meta-original_filename", originalFileName)
        logger.info("Adding original filename metadata: x-amz-meta-original_filename = $originalFileName")

        val createdByEntry = request.userMetadata?.firstOrNull { it.key.equals("created_by", ignoreCase = true) }
        val createdByStr = createdByEntry?.value ?: ""
        val createdByLong = createdByStr.toLongOrNull() ?: 129L
        generatePresignedUrlRequest.addRequestParameter("x-amz-meta-created_by", createdByStr)
        logger.info("Adding created_by metadata: x-amz-meta-created_by = $createdByStr (parsedLong=$createdByLong)")


        request.userMetadata?.forEach { (key, value) ->
            val sanitizedKey = key.lowercase().replace("[^a-zA-Z0-9-_]".toRegex(), "_")
            generatePresignedUrlRequest.addRequestParameter("x-amz-meta-$sanitizedKey", value)
            logger.info("Adding metadata: x-amz-meta-$sanitizedKey = $value")
        }
        // FIN METADATA BLOQUE

        logger.info("Generating signed URL...")
        val signedUrl = amazonS3.s3Client().generatePresignedUrl(generatePresignedUrlRequest)

        logger.info("Signed URL successfully generated: $signedUrl")
        return signedUrl
    }


    fun deleteFile(fileKey: String): Boolean {
        return try {
            val deleteObjectRequest = DeleteObjectRequest(s3Bucket, fileKey)
            amazonS3.s3Client().deleteObject(deleteObjectRequest)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun getPublicUrl(basePath: String): String {
        return amazonS3.s3Client().getUrl(publicS3Bucket, basePath).toString()
    }

    fun getFileMetadata(bucketName: String, objectKey: String): S3FileMetadata {
        return try {
            val headObjectRequest = HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .build()

            val headObjectResponse = amazonS3.s3SdkV2Client().headObject(headObjectRequest)

            val originalFileName = headObjectResponse.metadata()["file_name"]
            val fileSize = headObjectResponse.contentLength()
            val contentType = headObjectResponse.contentType()
            val metadata = headObjectResponse.metadata()

            logger.info("Extracted metadata for file: $originalFileName, size: $fileSize, type: $contentType, metadata: $metadata")

            S3FileMetadata(originalFileName, fileSize, contentType, metadata)
        } catch (e: S3Exception) {
            logger.error("S3 error fetching metadata for bucket: $bucketName, key: $objectKey", e)
            S3FileMetadata(null, null, null, emptyMap())
        } catch (e: Exception) {
            logger.error("Unexpected error fetching metadata for bucket: $bucketName, key: $objectKey", e)
            S3FileMetadata(null, null, null, emptyMap())
        }
    }

    fun getFileTags(fileName: String): MutableList<com.amazonaws.services.s3.model.Tag>? {
        try {
            val getTaggingRequest = GetObjectTaggingRequest(s3Bucket, fileName)
            val taggingResult = amazonS3.s3Client().getObjectTagging(getTaggingRequest)

            logger.info("Tags for file $fileName: ${taggingResult.tagSet}")

            return taggingResult.tagSet
        } catch (e: Exception) {
            logger.error("Error fetching tags for file $fileName", e)
            throw e
        }
    }

    fun getDownloadSignedUrl(bucket: String, filePath: String): URL {
        var objectKey = filePath.replace("//", "/")
        if (objectKey.startsWith("$bucket/")) {
            objectKey = objectKey.removePrefix("$bucket/")
        }

        logger.info("S3Service getDownloadSignedUrl - Bucket: $bucket, ObjectKey: $objectKey")

        val expiration = Date(System.currentTimeMillis() + 1000 * 60 * 60) // 1 hour
        val generatePresignedUrlRequest = GeneratePresignedUrlRequest(bucket, objectKey)
            .withMethod(HttpMethod.GET)
            .withExpiration(expiration)

        logger.info("Generating signed URL for download...")
        val signedUrl = amazonS3.s3Client().generatePresignedUrl(generatePresignedUrlRequest)

        logger.info("Signed Download URL successfully generated: $signedUrl")
        return signedUrl
    }

    fun getDownloadSignedUrlWithOriginalName(bucket: String, filePath: String): Pair<URL, String?> {
        var objectKey = filePath.replace("//", "/")
        if (objectKey.startsWith("$bucket/")) {
            objectKey = objectKey.removePrefix("$bucket/")
        }

        logger.info("S3Service getDownloadSignedUrlWithOriginalName - Bucket: $bucket, ObjectKey: $objectKey")

        // Obtener metadata para extraer el nombre original
        val metadata = getFileMetadata(bucket, objectKey)
        val originalFileName = metadata.metadata["original_filename"]
            ?: metadata.metadata["file_name"]
            ?: objectKey.substringAfterLast("/")

        logger.info("Original filename from metadata: $originalFileName")

        val expiration = Date(System.currentTimeMillis() + 1000 * 60 * 60) // 1 hour
        val generatePresignedUrlRequest = GeneratePresignedUrlRequest(bucket, objectKey)
            .withMethod(HttpMethod.GET)
            .withExpiration(expiration)

        // Agregar el nombre original como parámetro de descarga
        if (originalFileName != null) {
            generatePresignedUrlRequest.addRequestParameter("response-content-disposition", "attachment; filename=\"$originalFileName\"")
        }

        logger.info("Generating signed URL for download with original filename...")
        val signedUrl = amazonS3.s3Client().generatePresignedUrl(generatePresignedUrlRequest)

        logger.info("Signed Download URL successfully generated: $signedUrl")
        return Pair(signedUrl, originalFileName)
    }
}
