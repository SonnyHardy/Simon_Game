package com.example.mqtt;

import java.util.Map;
import java.util.stream.Collectors;

import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.eventbus.EventBus;
import io.vertx.mqtt.MqttClient;

public class MqttController {

    private static final Logger logger = LoggerFactory.getLogger(MqttController.class);
    private final MqttService mqttService;
    private final MqttClient mqttClient;

    private final EventBus eventBus;

    final String mqttMessagePrefix = System.getenv("MQTT_MESSAGE_PREFIX") != null ? System.getenv("MQTT_MESSAGE_PREFIX") : "group-38/";

    public MqttController(MqttClient mqttClient, Vertx vertx) {
        this.mqttClient = mqttClient;
        this.mqttService = new MqttService(mqttClient);
        this.eventBus = vertx.eventBus();
    }

    /* EVENTS empfangen und verarbeiten */
    public void registerEventBusConsumers() {

        // Game
        this.eventBus.consumer("game.created", msg -> {
            logger.info("Message received via EventBus: 'game.created'");
            mqttService.publishGameCreated((JsonObject) msg.body());
        });

        this.eventBus.consumer("game.join", msg -> {
            logger.info("Message received via EventBus: 'game.join'");
            mqttService.publishGameJoin((JsonObject) msg.body());
        });

        this.eventBus.consumer("game.start", msg -> {
            logger.info("Message received via EventBus: 'game.start'");
            mqttService.publishGameStart();
        });

        this.eventBus.consumer("game.stop", msg -> {
            logger.info("Message received via EventBus: 'game.stop'");
            mqttService.publishGameStop();
        });

        // Player status update
        this.eventBus.consumer("player.status", msg -> {
            logger.info("Message received via EventBus: 'player.status'");
            mqttService.publishUpdatePlayerStatus((JsonObject) msg.body());
        });

        // Color sequence
        this.eventBus.consumer("game.color.sequence", sequence -> {
            logger.info("Message received via EventBus: 'game.color.sequence'");
            JsonObject colorSequence = (JsonObject) sequence.body();
            mqttService.publishColorSequence(colorSequence);
        });

        // Game scores updated
        this.eventBus.consumer("game.scores.updated", scores -> {
            logger.info("Message received via EventBus: 'game.scores.updated'");
            JsonObject scoreData = (JsonObject) scores.body();
            mqttService.publishGameScores(scoreData);
        });

        // Player eliminated
        this.eventBus.consumer("game.player.eliminated", eliminationData -> {
            logger.info("Message received via EventBus: 'game.player.eliminated'");
            JsonObject eliminationInfo = (JsonObject) eliminationData.body();
            mqttService.publishPlayerEliminated(eliminationInfo);
        });

        // Game over
        this.eventBus.consumer("game.over", gameOverData -> {
            logger.info("Message received via EventBus: 'game.over'");
            JsonObject gameOverInfo = (JsonObject) gameOverData.body();
            mqttService.publishGameOver(gameOverInfo);
        });

        // Objects
        this.eventBus.consumer("object.created", msg -> {
            logger.info("Message received via EventBus: 'object.created'");
            mqttService.publishObjectCreated(msg.body().toString());
        });
        this.eventBus.consumer("mqtt.demo.message", msg -> {
            logger.info("Message received via EventBus: 'mqtt.message'");
            mqttService.publishDemoMessage(msg.body().toString());
        });

    }

    public void registerMqttConsumers() {

        mqttClient.publishHandler(message -> {

            Buffer payload = message.payload();
            String topic = message.topicName();

            logger.info("Message received via Mqtt. Topic: {}, Payload: {}", topic, payload);

            if (topic.equals(mqttMessagePrefix + "demo/hello_world")) {
                this.eventBus.publish("mqtt.demo.message", payload.toString());
            }else if (topic.equals(mqttMessagePrefix + "output")) {
                logger.info("Output message received: {}", payload.toString());
            }else logger.info("Handler for topic: {} not implemented", topic);

        });

        mqttClient.subscribe(Map.of(
                 mqttMessagePrefix + "demo/hello_world", 0,
                 mqttMessagePrefix + "test/output", 0
        ));

    }
}
