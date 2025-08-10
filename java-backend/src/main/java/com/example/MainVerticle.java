package com.example;

import java.util.List;

import com.example.game.GameController;
import com.example.gamePlayer.GamePlayerController;
import com.example.user.UserController;
import io.github.cdimascio.dotenv.Dotenv;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.database.DatabaseClient;
import com.example.game.GameStateManager;
import com.example.http.HttpController;
import com.example.http.HttpServerVerticle;
import com.example.mqtt.MqttVerticle;
import com.example.object.ObjectController;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;

public class MainVerticle extends AbstractVerticle {

    private static final Logger logger = LoggerFactory.getLogger(MainVerticle.class);
    Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing() // Ignore if the .env file is not present
            .load();

    @Override
    public void start(Promise<Void> startPromise) {
        setupJDBCPool();

        GameStateManager.getInstance(vertx);

        MqttVerticle mqtt = new MqttVerticle();
        HttpServerVerticle http = new HttpServerVerticle();

        vertx.deployVerticle(mqtt);
        vertx.deployVerticle(http);

        setupHttpVerticle(http);

        logger.info("🚀 Alle Verticles und GameStateManager gestartet.");

        startPromise.complete();


    }

    private void setupJDBCPool() {
        JsonObject config = new JsonObject()
                .put("DB_HOST", dotenv.get("DB_HOST") != null ? dotenv.get("DB_HOST") : "mariadb")
                .put("DB_PORT", dotenv.get("DB_PORT") != null ? Integer.parseInt(dotenv.get("DB_PORT")) : 3306)
                .put("DB_NAME", dotenv.get("DB_NAME") != null ? dotenv.get("DB_NAME") : "simon_game")
                .put("DB_USER", dotenv.get("DB_USER") != null ? dotenv.get("DB_USER") : "user")
                .put("DB_PASSWORD", dotenv.get("DB_PASSWORD") != null ? dotenv.get("DB_PASSWORD") : "userpassword");

        DatabaseClient.initialize(vertx, config);
    }

    private void setupHttpVerticle(HttpServerVerticle httpVerticle) {

        final List<HttpController> controllers = List.of(
                new ObjectController(vertx),

                // Add other controllers here
                new GameController(vertx),
                new UserController(vertx),
                new GamePlayerController(vertx)
        );

        controllers.forEach(it -> it.registerRoutes(httpVerticle.router));
    }

    public static void main(String[] args) {
        Vertx vertx = Vertx.vertx();
        vertx.deployVerticle(new MainVerticle(), res -> {
            if (res.succeeded()) {
                logger.info("Verticle deployment succeeded");
            } else {
                logger.error("Verticle deployment failed: {}", res.cause().getMessage());
            }
        });
    }
}
