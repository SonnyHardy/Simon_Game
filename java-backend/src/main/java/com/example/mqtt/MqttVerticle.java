package com.example.mqtt;

import io.vertx.core.AbstractVerticle;
import io.vertx.mqtt.MqttClient;
import io.vertx.mqtt.MqttClientOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MqttVerticle extends AbstractVerticle {

    private static final Logger logger = LoggerFactory.getLogger(MqttVerticle.class);

    @Override
    public void start() {

        //String mqttBrokerUrl = System.getenv("MQTT_BROKER_URL") != null ? System.getenv("MQTT_BROKER_URL") : "ws://iti-mqtt.mni.thm.de:9001";
        String mqttBrokerUrl = System.getenv("MQTT_BROKER_URL") != null ? System.getenv("MQTT_BROKER_URL") : "iti-mqtt.mni.thm.de";
        //int mqttBrokerPort = System.getenv("MQTT_BROKER_PORT") != null ? Integer.parseInt(System.getenv("MQTT_BROKER_PORT")) : 1883;
        int mqttBrokerPort = System.getenv("MQTT_BROKER_PORT") != null ? Integer.parseInt(System.getenv("MQTT_BROKER_PORT")) : 9001;
        String mqttUsername = System.getenv("MQTT_USERNAME") != null ? System.getenv("MQTT_USERNAME") : "group-38";
        String mqttPassword = System.getenv("MQTT_PASSWORD") != null ? System.getenv("MQTT_PASSWORD") : "S4k#sL8yNp1X";


        MqttClientOptions options = new MqttClientOptions()
                .setAutoKeepAlive(true)
                .setUsername(mqttUsername)
                .setPassword(mqttPassword);
        //.setUsername(dotenv.get("MQTT_USERNAME") != null ? dotenv.get("MQTT_USERNAME") : "your_mqtt_username")
                //.setPassword(dotenv.get("MQTT_PASSWORD") != null ? dotenv.get("MQTT_PASSWORD") : "your_mqtt_password");

        MqttClient mqttClient = MqttClient.create(vertx, options);

        //String mqttHost = dotenv.get("MQTT_HOST") != null ? dotenv.get("MQTT_HOST") : "mosquitto";
        mqttClient.connect(mqttBrokerPort, mqttBrokerUrl, ar -> {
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
