package com.example.gamePlayer;

import com.example.game.GameRepository;
import com.example.user.UserRepository;
import io.vertx.core.AsyncResult;
import io.vertx.core.CompositeFuture;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;

import java.util.NoSuchElementException;

@Slf4j
public class GamePlayerService {

    private final GamePlayerRepository gamePlayerRepository;
    private final GameRepository gameRepository;
    private final UserRepository userRepository;

    public GamePlayerService() {
        this.gamePlayerRepository = new GamePlayerRepository();
        this.gameRepository = new GameRepository();
        this.userRepository = new UserRepository();
    }

    public void joinGame(String userId, int inviteCodeInt, Handler<AsyncResult<JsonObject>> resultHandler) {

        Future<JsonObject> gameFuture = Future.future(promise -> gameRepository.getGameByInviteCode(inviteCodeInt, promise));
        Future<JsonObject> userFuture = Future.future(promise -> userRepository.getUserById(userId, promise));

        CompositeFuture.all(gameFuture, userFuture)
                .compose(composite -> {
                    JsonObject game = composite.resultAt(0);
                    JsonObject user = composite.resultAt(1);

                    if (game == null) {
                        return Future.failedFuture(new NoSuchElementException(gameFuture.cause().getMessage()));
                    }

                    if (user == null) {
                        return Future.failedFuture(new NoSuchElementException("User not found with id: " + userId));
                    }

                    if (!game.getString("status").equals("PENDING")) {
                        return Future.failedFuture(new RuntimeException("Game is already in progress or finished"));
                    }

                    log.info("Game found: {}", game.encodePrettily());
                    log.info("User found: {}", user.encodePrettily());

                    String gameId = game.getString("id");
                    log.info("Game Id: {}", gameId);
                    String username = user.getString("username");
                    log.info("Username: {}", username);

                    // Check if the user is already in the game
                    return Future.<Boolean>future(promise -> gamePlayerRepository.isPlayerInGame(gameId, userId, promise))
                            .compose(isPlayerInGame -> {
                                if (isPlayerInGame) {
                                    log.error("User {} is already in game: {}", username, gameId);
                                    return Future.failedFuture(new RuntimeException(username + " is already in game: " + gameId));
                                }

                                // Join the game
                                log.info("User {} is joining game: {}", username, gameId);
                                return Future.<JsonObject>future(promise -> gamePlayerRepository.joinGame(gameId, userId, username, promise));
                            });
                }).onComplete(resultHandler);

    }

}
