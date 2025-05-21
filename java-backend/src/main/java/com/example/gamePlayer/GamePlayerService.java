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

    public void joinGame(String gameId, String userId, int inviteCodeInt, Handler<AsyncResult<JsonObject>> resultHandler) {

        Future<JsonObject> gameFuture = Future.future(promise -> gameRepository.getGameById(gameId, promise));
        Future<JsonObject> userFuture = Future.future(promise -> userRepository.getUserById(userId, promise));

        CompositeFuture.all(gameFuture, userFuture)
                .compose(composite -> {
                    JsonObject game = composite.resultAt(0);
                    JsonObject user = composite.resultAt(1);

                    if (game == null) {
                        return Future.failedFuture(new NoSuchElementException("Game not found with id: " + gameId));
                    }

                    if (user == null) {
                        return Future.failedFuture(new NoSuchElementException("User not found with id: " + userId));
                    }

                    log.info("Game found: {}", game.encodePrettily());
                    log.info("User found: {}", user.encodePrettily());

                    if (game.getInteger("invite_code") != null && game.getInteger("invite_code") != inviteCodeInt) {
                        return Future.<JsonObject>failedFuture(new IllegalArgumentException("Invalid invite code: " + inviteCodeInt));
                    }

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

        /*// check if the gameId and inviteCode are valid
        this.gameRepository.getGameById(gameId, res -> {
            if (res.succeeded()) {
                JsonObject game = res.result();
                log.info("Game found: {}", game.encodePrettily());

                if (game.getInteger("invite_code") != null && game.getInteger("invite_code") != inviteCodeInt) {
                    resultHandler.handle(Future.failedFuture(new IllegalArgumentException("Invalid invite code: " + inviteCodeInt)));
                }

            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });

        final String[] username = new String[1];
        // check if the userId is valid
        this.userRepository.getUserById(userId, res -> {
            if (res.succeeded()) {
                JsonObject user = res.result();
                username[0] = user.getString("username");
                log.info("User found: {}", user.encodePrettily());
            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });

        this.gamePlayerRepository.isPlayerInGame(gameId, userId, res -> {
            if (res.succeeded()) {
                boolean isPlayerInGame = res.result();
                if (isPlayerInGame) {
                    resultHandler.handle(Future.failedFuture(new RuntimeException(username[0] + " is already in game: " + gameId)));
                } else {
                    // join the game
                    this.gamePlayerRepository.joinGame(gameId, userId, username[0], resp -> {
                        if (resp.succeeded()) {
                            JsonObject response = resp.result();
                            resultHandler.handle(Future.succeededFuture(response));
                        } else {
                            resultHandler.handle(Future.failedFuture(resp.cause()));
                        }
                    });
                }
            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });*/

    }

}
