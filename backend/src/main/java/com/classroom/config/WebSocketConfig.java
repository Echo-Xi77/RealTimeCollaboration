package com.classroom.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP over 原生 WebSocket 配置。
 *
 * 为什么用 setAllowedOriginPatterns("*") 而不是 setAllowedOrigins("*")：
 * Spring Boot 3（Spring Framework 6）在 setAllowedOrigins("*") 下会拒绝携带
 * 凭据的跨域握手并直接报错，originPatterns 是官方推荐的放开跨域方式。
 *
 * 为什么不调 .withSockJS()：宪法禁用 SockJS。前端用原生 WebSocket
 * （@stomp/stompjs 的 brokerURL: ws://localhost:8080/ws），无需降级方案。
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic 前缀的消息由内置简单代理广播给订阅者
        registry.enableSimpleBroker("/topic");
        // 客户端发到 /app/xxx 的消息路由给 @MessageMapping("xxx") 处理
        registry.setApplicationDestinationPrefixes("/app");
    }
}
