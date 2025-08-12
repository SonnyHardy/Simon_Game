package com.example.mqtt;

import java.util.Map;
import java.util.stream.Collectors;

import com.example.gamePlayer.GamePlayerService;
import com.example.gamePlayer.GamePlayerStatus;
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
    private final GamePlayerService gamePlayerService;

    private final EventBus eventBus;

    final String mqttMessagePrefix = System.getenv("MQTT_MESSAGE_PREFIX") != null ? System.getenv("MQTT_MESSAGE_PREFIX") : "group-38/";

    public MqttController(MqttClient mqttClient, Vertx vertx) {
        this.mqttClient = mqttClient;
        this.mqttService = new MqttService(mqttClient);
        this.gamePlayerService = new GamePlayerService();
        this.eventBus = vertx.eventBus();
    }

    /* EVENTS empfangen und verarbeiten */
    public void registerEventBusConsumers() {

        // Game
        /*this.eventBus.consumer("game.created", msg -> {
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
        });*/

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

    }

    public void registerMqttConsumers() {

        mqttClient.subscribe(Map.of(
                mqttMessagePrefix + "demo/hello_world", 0,
                mqttMessagePrefix + "simon/game/player/status/request", 0
        ));

        mqttClient.publishHandler(message -> {

            Buffer payload = message.payload();
            String topic = message.topicName();

            logger.info("Message received via Mqtt. Topic: {}, Payload: {}", topic, payload);

            if (topic.equals(mqttMessagePrefix + "demo/hello_world")) {
                this.eventBus.publish("mqtt.demo.message", payload.toString());
            } else if (topic.equals(mqttMessagePrefix + "simon/game/player/status/request")) {
                logger.info("Player status update request received: {}", payload.toString());
                handlePlayerStatusUpdateRequest(payload.toString());
            } else {
                logger.info("Handler for topic: {} not implemented", topic);
            }

        });

        mqttClient.subscribeCompletionHandler(subAck -> {
                logger.info("Successfully subscribed to MQTT topics, packetId: {}", subAck.messageId());
        });

    }

    private void handlePlayerStatusUpdateRequest(String payloadString) {
        try {
            JsonObject requestData = new JsonObject(payloadString);

            String playerId = requestData.getString("playerId");
            String status = requestData.getString("status");
            String gameId = requestData.getString("gameId");
            String controllerId = requestData.getString("controllerId");

            logger.info("Processing player status update request: playerId={}, status={}, gameId={}, controllerId={}",
                playerId, status, gameId, controllerId);

            if (playerId == null || status == null || gameId == null) {
                logger.error("Invalid player status update request - missing required fields: {}", requestData.encodePrettily());
                return;
            }

            // Convert status string to enum
            GamePlayerStatus playerStatus;
            try {
                playerStatus = GamePlayerStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                logger.error("Invalid player status: {}", status);
                return;
            }

            // Call GamePlayerService to update the status
            gamePlayerService.updatePlayerStatus(playerId, playerStatus, gameId)
                .onSuccess(result -> {
                    logger.info("Player status updated successfully via MQTT: playerId={}, status={}", playerId, status);

                    // Publish the updated status back to MQTT for UI updates
                    JsonObject statusUpdate = new JsonObject()
                        .put("playerId", playerId)
                        .put("status", playerStatus.toString())
                        .put("gameId", gameId);

                    String responseTopic = mqttMessagePrefix + "simon/game/player/status";
                    mqttService.publishUpdatePlayerStatus(statusUpdate);
                    logger.debug("Published player status update to MQTT topic: {}", responseTopic);
                })
                .onFailure(error -> {
                    logger.error("Failed to update player status via MQTT: playerId={}, status={}, error={}",
                        playerId, status, error.getMessage());
                });

        } catch (Exception e) {
            logger.error("Error processing player status update request: {}", e.getMessage(), e);
        }
    }
}
