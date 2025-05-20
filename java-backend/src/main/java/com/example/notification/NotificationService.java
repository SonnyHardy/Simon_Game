package com.example.notification;

import com.example.mqtt.MqttService;
import io.vertx.mqtt.MqttClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NotificationService {

    private final MqttClient mqttClient;

    private static final Logger logger = LoggerFactory.getLogger(MqttService.class);

    public NotificationService(MqttClient mqttClient) {
        this.mqttClient = mqttClient;
    }
}
