package com.example.mqtt;

import io.github.cdimascio.dotenv.Dotenv;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.vertx.core.AbstractVerticle;
import io.vertx.mqtt.MqttClient;
import io.vertx.mqtt.MqttClientOptions;

public class MqttVerticle extends AbstractVerticle {

    private static final Logger logger = LoggerFactory.getLogger(MqttVerticle.class);
    Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing() // Ignore if the .env file is not present
            .load();

    @Override
    public void start() {

        MqttClientOptions options = new MqttClientOptions()
                .setAutoKeepAlive(true)
                .setUsername(dotenv.get("MQTT_USERNAME") != null ? dotenv.get("MQTT_USERNAME") : "your_mqtt_username")
                .setPassword(dotenv.get("MQTT_PASSWORD") != null ? dotenv.get("MQTT_PASSWORD") : "your_mqtt_password");

        MqttClient mqttClient = MqttClient.create(vertx, options);

        String mqttHost = dotenv.get("MQTT_HOST") != null ? dotenv.get("MQTT_HOST") : "mosquitto";
        mqttClient.connect(1883, mqttHost, ar -> {
            if (ar.succeeded()) {
                logger.info("Connected to MQTT broker successfully!");

                MqttController mqttController = new MqttController(mqttClient, vertx);
                mqttController.registerEventBusConsumers();
                mqttController.registerMqttConsumers();

            } else {
                logger.error("Failed to connect to MQTT: {}", ar.cause().getMessage());
            }
        });

    }
}
