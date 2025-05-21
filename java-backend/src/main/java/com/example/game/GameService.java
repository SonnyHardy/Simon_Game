package com.example.game;

import com.example.gamePlayer.GamePlayerRepository;
import com.example.user.UserRepository;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GameService {

    private static final Logger log = LoggerFactory.getLogger(GameService.class);
    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final GamePlayerRepository gamePlayerRepository;

    public GameService() {
        this.gameRepository = new GameRepository();
        this.userRepository = new UserRepository();
        this.gamePlayerRepository = new GamePlayerRepository();
    }

    public void createGame(GameRequest gameRequest, Handler<AsyncResult<JsonObject>> resultHandler) {
        final String[] username = new String[1];
        // Validate hostId
        userRepository.getUserById(gameRequest.hostId(), res -> {
            if (res.succeeded()) {
                JsonObject user = res.result();
                log.info("User found: {}", user.encodePrettily());
                username[0] = user.getString("username");
                log.info("Username: {}", username[0]);
            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });

        final String[] gameId = new String[1];
        // Delegate game creation to repository
        gameRepository.createGame(gameRequest, res -> {
            if (res.succeeded()) {
                log.info("Game created successfully: {}", res.result().encodePrettily());
                gameId[0] = res.result().getString("gameId");
                log.info("Game ID: {}", gameId[0]);

                // join the game after creation
                gamePlayerRepository.joinGame(gameId[0], gameRequest.hostId(), username[0], resp -> {
                    if (resp.failed()) resultHandler.handle(Future.failedFuture(resp.cause()));
                });

                resultHandler.handle(Future.succeededFuture(res.result()));
            }
        });

    }

}
