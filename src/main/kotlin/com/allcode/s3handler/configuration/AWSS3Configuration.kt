package com.allcode.s3handler.configuration

import com.amazonaws.auth.AWSCredentials
import com.amazonaws.auth.AWSStaticCredentialsProvider
import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.client.builder.AwsClientBuilder
import com.amazonaws.services.s3.AmazonS3
import com.amazonaws.services.s3.AmazonS3ClientBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import java.net.URI

@Configuration
class AWSS3Configuration {

    @Value("\${AWS_ACCESS_KEY_ID}")
    lateinit var accessKeyId: String

    @Value("\${AWS_SECRET_ACCESS_KEY}")
    lateinit var secretAccessKey: String

    @Value("\${AWS_S3_REGION}")
    lateinit var s3Region: String

    @Value("\${AWS_S3_ENDPOINT:}")
    lateinit var s3Endpoint: String

    /**
     * AmazonS3 Client (AWS SDK v1)
     */
    @Bean
    fun s3Client(): AmazonS3 {
        val awsCredentials: AWSCredentials = BasicAWSCredentials(accessKeyId, secretAccessKey)
        val clientBuilder = AmazonS3ClientBuilder.standard()
            .withCredentials(AWSStaticCredentialsProvider(awsCredentials))

        return if (s3Endpoint.isNotBlank()) {
            clientBuilder.withEndpointConfiguration(
                AwsClientBuilder.EndpointConfiguration(s3Endpoint, s3Region)
            ).withPathStyleAccessEnabled(true)
                .build()
        } else {
            clientBuilder.withRegion(s3Region).build()
        }
    }

    /**
     * S3Client (AWS SDK v2)
     */
    @Bean
    fun s3SdkV2Client(): S3Client {
        val awsCredentials = AwsBasicCredentials.create(accessKeyId, secretAccessKey)

        val builder = S3Client.builder()
            .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
            .region(Region.of(s3Region))

        return if (s3Endpoint.isNotBlank()) {
            builder.endpointOverride(URI.create(s3Endpoint))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build()
        } else {
            builder.build()
        }
    }
}
