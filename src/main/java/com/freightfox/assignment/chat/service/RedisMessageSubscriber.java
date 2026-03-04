package com.freightfox.assignment.chat.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/**
 * Redis Pub/Sub subscriber that listens for real-time chat messages.
 * All subscribed users receive messages broadcast to their chat room channel.
 */
@Slf4j
@Component
public class RedisMessageSubscriber implements MessageListener {

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel());
        String body = new String(message.getBody());
        log.info("[Pub/Sub] Received on channel '{}': {}", channel, body);
    }
}
