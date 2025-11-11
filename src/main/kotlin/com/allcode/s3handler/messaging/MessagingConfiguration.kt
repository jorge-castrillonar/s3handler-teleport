package com.allcode.s3handler.messaging

import com.allcode.s3handler.messaging.ActiveMQMessaging
import com.allcode.s3handler.messaging.IMessageProvider
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class MessagingConfiguration {
    @Bean(name = ["activeMQMessaging"])
    @ConditionalOnProperty(prefix = "auth.messaging", name = ["type"], havingValue = "activemq")
    fun activeMQ(): IMessageProvider {
        return ActiveMQMessaging()
    }
}
