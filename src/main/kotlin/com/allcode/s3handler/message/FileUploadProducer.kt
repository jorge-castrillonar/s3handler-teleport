package com.allcode.s3handler.message

import org.springframework.jms.core.JmsTemplate
import org.springframework.stereotype.Service

@Service
class FileUploadProducer(private val jmsTemplate: JmsTemplate) {

    fun sendMessage(destination: String, message: String) {
        println("sendMessage() queue: $destination  message: $message")
        jmsTemplate.convertAndSend(destination, message)
    }
}