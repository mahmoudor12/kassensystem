package com.example.demo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Map;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class WebSocketStatusController {

    private final SimpMessagingTemplate messagingTemplate;

    // Vom Frontend aufgerufener Endpunkt: /app/order/placed
    @MessageMapping("/order/placed")
    public void orderPlaced(@Payload Map<String, Object> payload) {
        Long tableId = Long.valueOf(payload.get("tableId").toString());
        String destination = "/topic/table/" + tableId + "/status";

        Map<String, Object> message = Map.of(
                "orderId", payload.get("orderId"),
                "status", "NEW"
        );

        messagingTemplate.convertAndSend(destination, Optional.of(message));
    }

    // Methode für andere Services, um Statusänderungen zu senden
    public void sendOrderStatusUpdate(Long tableId, Long orderId, String status) {
        String destination = "/topic/table/" + tableId + "/status";
        Map<String, Object> message = Map.of(
                "orderId", orderId,
                "status", status
        );
        messagingTemplate.convertAndSend(destination, Optional.of(message));
    }
}