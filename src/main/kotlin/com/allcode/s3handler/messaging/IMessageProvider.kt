package com.allcode.s3handler.messaging

interface IMessageProvider {
    fun send(queue: String, message: String)
}