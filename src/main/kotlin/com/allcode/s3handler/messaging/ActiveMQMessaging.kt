package com.allcode.s3handler.messaging

import com.allcode.s3handler.messaging.IMessageProvider
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jms.core.JmsTemplate

class ActiveMQMessaging : IMessageProvider {
    @Autowired
    lateinit var jmsTemplate: JmsTemplate

    override fun send(queue: String, message: String) {
        jmsTemplate.convertAndSend(queue, message)
    }
}
