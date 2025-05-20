package com.example.game;

import com.example.user.UserRepository;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;

public class GameService {

    private final GameRepository gameRepository;
    private final UserRepository userRepository;

    public GameService() {
        this.gameRepository = new GameRepository();
        this.userRepository = new UserRepository();
    }

    public void createGame(GameRequest gameRequest, Handler<AsyncResult<JsonObject>> resultHandler) {
        // Validate hostId
        userRepository.getUserById(gameRequest.hostId(), res -> {
            if (res.failed()) {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });
        // Delegate game creation to repository
        gameRepository.createGame(gameRequest, resultHandler);
    }

}
