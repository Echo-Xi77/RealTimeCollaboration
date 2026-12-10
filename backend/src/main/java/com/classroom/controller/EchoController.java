package com.classroom.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

/**
 * 连通性验证专用：把 /app/echo 收到的消息原样广播回 /topic/echo。
 * 不含任何业务字段与类型，卡 4/5 落地房间逻辑后此控制器仅作排障保留。
 */
@Controller
public class EchoController {

    @MessageMapping("/echo")
    @SendTo("/topic/echo")
    public String echo(String message) {
        return message;
    }
}
