package com.example.gamePlayer;

import com.example.game.GameRepository;
import com.example.gameTurn.GameTurnModel;
import com.example.gameTurn.GameTurnRepository;
import com.example.user.UserRepository;
import io.vertx.core.AsyncResult;
import io.vertx.core.CompositeFuture;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Slf4j
public class GamePlayerService {

    private final GamePlayerRepository gamePlayerRepository;
    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final GameTurnRepository gameTurnRepository;

    public GamePlayerService() {
        this.gamePlayerRepository = new GamePlayerRepository();
        this.gameRepository = new GameRepository();
        this.userRepository = new UserRepository();
        this.gameTurnRepository = new GameTurnRepository();
    }

    public void joinGame(String userId, int inviteCode, Handler<AsyncResult<JsonObject>> resultHandler) {

        Future<JsonObject> gameFuture = Future.future(promise -> gameRepository.getGameByInviteCode(inviteCode, promise));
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

    public Future<Void> updatePlayerStatus(String playerId, GamePlayerStatus status, String gameId) {
        return Future.future(promise -> gameRepository.getGameById(gameId, res -> {
            if (res.succeeded()) {
                JsonObject game = res.result();
                String gameStatus = game.getString("status");

                if (gameStatus != null && (gameStatus.equals("IN_PROGRESS") || gameStatus.equals("FINISHED"))) {
                    promise.fail(new IllegalArgumentException("Game is already in progress or finished"));
                    return;
                }

                // Get user by playerId and then update player status
                Future.<JsonObject>future(userPromise -> userRepository.getUserById(playerId, userPromise))
                    .compose(user -> gamePlayerRepository.updatePlayerStatus(playerId, status, gameId))
                    .onSuccess(result -> promise.complete())
                    .onFailure(promise::fail);

            } else {
                promise.fail(new NoSuchElementException("Game not found with id: " + gameId));
            }
        }));
    }

    public Future<GamePlayerModel> getNextPlayer(String gameId) {
        log.info("Getting next player for game: {}", gameId);
        
        return gamePlayerRepository.getAllPlayers(gameId)
            .compose(players -> {
                if (players == null || players.isEmpty()) {
                    return Future.failedFuture(new NoSuchElementException("No players found for game: " + gameId));
                }
                
                log.info("Found {} players for game {}", players.size(), gameId);
                
                // Log player details for debugging
                for (GamePlayerModel player : players) {
                    log.info("Player: userId={}, playerOrder={}, isEliminated={}, status={}", 
                        player.getUserId(), player.getPlayerOrder(), player.isEliminated(), player.getStatus());
                }

                return gameTurnRepository.getLastTurn(gameId)
                    .compose(optionalLastTurn -> {
                        log.info("Last turn retrieved: {}", optionalLastTurn.isPresent() ? optionalLastTurn.get().toString() : "None");
                        GameTurnModel lastTurn = optionalLastTurn.orElse(null);
                        log.info("Last turn found: {}", lastTurn != null ? lastTurn.toString() : "None");
                        GamePlayerModel nextPlayer;
                        
                        if (lastTurn == null) {
                            // First turn - get player with order 1
                            log.info("No previous turns found, selecting first player");
                            nextPlayer = players.stream()
                                .filter(player -> player.getPlayerOrder() == 1)
                                .findFirst()
                                .orElse(null);
                            
                            if (nextPlayer == null) {
                                // Fallback: get player with lowest order
                                nextPlayer = players.stream()
                                    .filter(player -> !player.isEliminated())
                                    .min(Comparator.comparingInt(GamePlayerModel::getPlayerOrder))
                                    .orElse(null);
                            }
                        } else {
                            // Find next player based on previous turn
                            String previousPlayerId = lastTurn.getPlayerId();
                            log.info("Previous player: {}", previousPlayerId);
                            
                            int previousPlayerOrder = players.stream()
                                .filter(player -> player.getUserId().equals(previousPlayerId))
                                .findFirst()
                                .map(GamePlayerModel::getPlayerOrder)
                                .orElse(-1);
                            
                            log.info("Previous player order: {}", previousPlayerOrder);

                            // Find next non-eliminated player with higher order
                            nextPlayer = players.stream()
                                .filter(player -> !player.isEliminated())
                                .filter(player -> player.getPlayerOrder() > previousPlayerOrder)
                                .min(Comparator.comparingInt(GamePlayerModel::getPlayerOrder))
                                .orElse(null);

                            // If no player found, wrap around to first non-eliminated player
                            if (nextPlayer == null) {
                                nextPlayer = players.stream()
                                    .filter(player -> !player.isEliminated())
                                    .min((p1, p2) -> Integer.compare(p1.getPlayerOrder(), p2.getPlayerOrder()))
                                    .orElse(null);
                            }
                        }

                        if (nextPlayer == null) {
                            log.error("No valid next player found for game: {}", gameId);
                            return Future.failedFuture(new NoSuchElementException("No valid next player found for game: " + gameId));
                        }

                        log.info("Next player selected: userId={}, playerOrder={}", 
                            nextPlayer.getUserId(), nextPlayer.getPlayerOrder());
                        
                        return Future.succeededFuture(nextPlayer);
                    });
            });
    }

}