package com.example.gamePlayer;

import com.example.database.DatabaseClient;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.Tuple;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;

@Slf4j
public class GamePlayerRepository {

    // Database connection pool
    private final JDBCPool jdbcPool;

    public GamePlayerRepository() {
        this.jdbcPool = DatabaseClient.getInstance();
    }

    public Future<GamePlayerModel> getGamePlayer(String playerId, String gameId) {
        // Prepare the SQL statement
        String sql = "SELECT * FROM game_players WHERE user_id = ? AND game_id = ?";

        // Execute select query
        return Future.future(promise -> jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(playerId, gameId), ar -> {
                    if (ar.succeeded()) {
                        if (ar.result().size() > 0) {
                            Row row = ar.result().iterator().next();
                            GamePlayerModel gamePlayer = GamePlayerModel.builder()
                                    .gameId(row.getString("game_id"))
                                    .userId(row.getString("user_id"))
                                    .playerOrder(row.getInteger("player_order"))
                                    .gameRound(row.getInteger("game_round"))
                                    .totalMoveTime(row.getInteger("total_move_time"))
                                    .isEliminated(row.getBoolean("is_eliminated"))
                                    .status(GamePlayerStatus.valueOf(row.getString("status")))
                                    .build();
                            promise.complete(gamePlayer);
                        } else {
                            promise.fail(new NoSuchElementException("No player found with id: " + playerId));
                        }
                    } else {
                        promise.fail(ar.cause());
                    }
                }));
    }

    public void joinGame(String gameId, String userId, String controllerId, String username, Handler<AsyncResult<JsonObject>> resultHandler) {

        // Prepare the object GamePlayerModel
        GamePlayerModel gamePlayerModel = GamePlayerModel.builder()
                .gameId(gameId)
                .userId(userId)
                .controllerId(controllerId)
                .joinedAt(LocalDateTime.now())
                .build();

        // Next player order
        Future.<Integer>future(promise -> getNextPlayerOrder(gameId, promise))
                .onSuccess(order -> {
                    gamePlayerModel.setPlayerOrder(order);

                    // Prepare the SQL statement
                    String sql = "INSERT INTO game_players (game_id, user_id, controller_id, player_order, joined_at) " +
                            "VALUES (?, ?, ?, ?, ?)";

                    // Execute insert query
                    jdbcPool.preparedQuery(sql)
                            .execute(Tuple.of(
                                    gamePlayerModel.getGameId(),
                                    gamePlayerModel.getUserId(),
                                    gamePlayerModel.getControllerId(),
                                    gamePlayerModel.getPlayerOrder(),
                                    gamePlayerModel.getJoinedAt()
                            ), ar -> {
                                if (ar.succeeded()) {
                                    JsonObject response = new JsonObject();
                                    response.put("message", username + " joined the game successfully");
                                    response.put("userId", gamePlayerModel.getUserId());
                                    response.put("controllerId", gamePlayerModel.getControllerId());
                                    response.put("username", username);
                                    response.put("playerOrder", order);
                                    response.put("gameId", gamePlayerModel.getGameId());
                                    resultHandler.handle(Future.succeededFuture(response));
                                } else {
                                    resultHandler.handle(Future.failedFuture(ar.cause()));
                                }
                            });
                })
                .onFailure(err -> {
                    log.error("Failed to get next player order for game {}: {}", gameId, err.getMessage());
                });

    }

    public void isPlayerInGame(String gameId, String userId, Handler<AsyncResult<Boolean>> resultHandler) {
        // Prepare the SQL statement
        String sql = "SELECT * FROM game_players WHERE game_id = ? AND user_id = ?";

        // Execute select query
        jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(gameId, userId), ar -> {
                    if (ar.succeeded()) {
                        resultHandler.handle(Future.succeededFuture(ar.result().size() > 0));
                    } else {
                        resultHandler.handle(Future.failedFuture(ar.cause()));
                    }
                });
    }

    public void getNextPlayerOrder(String gameId, Handler<AsyncResult<Integer>> resultHandler) {
        // Prepare the SQL statement to get the maximum player order
        String sql = "SELECT COALESCE(MAX(player_order), 0) AS max_order FROM game_players WHERE game_id = ?";

        // Execute select query
        jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(gameId), ar -> {
                    if (ar.succeeded()) {
                        int nextOrder = ar.result().iterator().next().getInteger("max_order") + 1;
                        resultHandler.handle(Future.succeededFuture(nextOrder));
                    } else {
                        resultHandler.handle(Future.failedFuture(ar.cause()));
                    }
                });
    }

    public Future<Void> updatePlayerStatus(String playerId, GamePlayerStatus status, String gameId) {
        // Prepare the SQL statement to update player status
        String sql = "UPDATE game_players SET status = ? WHERE user_id = ? AND game_id = ?";

        // Execute update query
        return Future.future(promise -> jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(status.toString(), playerId, gameId), result -> {
                    if (result.succeeded()) {
                        promise.complete();
                    } else {
                        promise.fail(result.cause());
                    }
                }));
    }

    public Future<Void> updateGamePlayer(GamePlayerModel gamePlayer) {
        // Prepare the SQL statement to update game player
        String sql = "UPDATE game_players SET game_round = ?, total_move_time = ?, is_eliminated = ? " +
                     "WHERE user_id = ? AND game_id = ?";

        // Execute update query
        return Future.future(promise -> jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(
                        gamePlayer.getGameRound(),
                        gamePlayer.getTotalMoveTime(),
                        gamePlayer.isEliminated(),
                        gamePlayer.getUserId(),
                        gamePlayer.getGameId()
                ), ar -> {
                    if (ar.succeeded()) {
                        log.info("Successfully updated game player: {}", gamePlayer.getUserId());
                        promise.complete();
                    } else {
                        log.error("Failed to update game player: {}. Error: {}", gamePlayer.getUserId(), ar.cause().getMessage());
                        promise.fail(ar.cause());
                    }
                }));
    }

    public Future<List<GamePlayerModel>> getAllPlayers(String gameId) {
        // Prepare the SQL statement to get all players in a game
        String sql = "SELECT * FROM game_players WHERE game_id = ?";

        // Execute select query
        return Future.future(promise -> jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(gameId), ar -> {
                    if (ar.succeeded()) {
                        log.info("Successfully fetched players for game ID: {}", gameId);
                        List<GamePlayerModel> players = new ArrayList<>();
                                for (Row row : ar.result()) {
                                    players.add(GamePlayerModel.builder()
                                            .gameId(row.getString("game_id"))
                                            .userId(row.getString("user_id"))
                                            .playerOrder(row.getInteger("player_order"))
                                            .gameRound(row.getInteger("game_round"))
                                            .isEliminated(row.getBoolean("is_eliminated"))
                                            .status(GamePlayerStatus.valueOf(row.getString("status")))
                                            .build());
                                }
                        promise.complete(players);
                    } else {
                        promise.fail(ar.cause());
                    }
                }));
    }
}
