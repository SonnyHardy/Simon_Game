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

        // Requête atomique pour éviter les race conditions
        String checkAndInsertSql = """
            INSERT INTO game_players (game_id, user_id, controller_id, player_order, joined_at) 
            SELECT ?, ?, ?, COALESCE(MAX(gp.player_order), 0) + 1, ?
            FROM games g
            LEFT JOIN game_players gp ON g.id = gp.game_id
            WHERE g.id = ? 
            AND NOT EXISTS (
                SELECT 1 FROM game_players 
                WHERE game_id = ? AND user_id = ?
            )
            GROUP BY g.id
        """;

        // Execute insert query
        jdbcPool.preparedQuery(checkAndInsertSql)
                .execute(Tuple.of(
                        gamePlayerModel.getGameId(), gamePlayerModel.getUserId(), gamePlayerModel.getControllerId(), LocalDateTime.now(),
                        gamePlayerModel.getGameId(),
                        gamePlayerModel.getGameId(), gamePlayerModel.getUserId()
                ), ar -> {
                    if (ar.succeeded()) {
                        if (ar.result().rowCount() > 0) {
                            // Successfully inserted - get the player order that was assigned
                            String getOrderSql = "SELECT player_order FROM game_players WHERE game_id = ? AND user_id = ?";

                            jdbcPool.preparedQuery(getOrderSql)
                                    .execute(Tuple.of(gameId, userId), orderAr -> {
                                        if (orderAr.succeeded() && orderAr.result().size() > 0) {
                                            int playerOrder = orderAr.result().iterator().next().getInteger("player_order");

                                            JsonObject response = new JsonObject();
                                            response.put("message", username + " joined the game successfully");
                                            response.put("userId", userId);
                                            response.put("controllerId", controllerId);
                                            response.put("username", username);
                                            response.put("playerOrder", playerOrder);
                                            response.put("status", GamePlayerStatus.NOT_READY.name());
                                            response.put("gameId", gameId);

                                            log.info("Player {} successfully joined game {} with order {}", username, gameId, playerOrder);
                                            resultHandler.handle(Future.succeededFuture(response));
                                        } else {
                                            resultHandler.handle(Future.failedFuture(new RuntimeException("Failed to retrieve player order after insertion")));
                                        }
                                    });
                        } else {
                            // No rows inserted - player already exists
                            // ✅ Utiliser un type d'exception spécifique pour les doublons
                            String errorMsg = username + " is already in game: " + gameId;
                            log.warn("Attempted duplicate join: {}", errorMsg);
                            resultHandler.handle(Future.failedFuture(new IllegalArgumentException(errorMsg)));
                        }
                    } else {
                        // ✅ Gérer spécifiquement les erreurs de contrainte
                        String errorMessage = ar.cause().getMessage();
                        if (errorMessage.contains("Duplicate entry") || errorMessage.contains("PRIMARY")) {
                            String duplicateMsg = username + " is already in game: " + gameId;
                            log.warn("Database constraint violation - duplicate join attempt: {}", duplicateMsg);
                            resultHandler.handle(Future.failedFuture(new IllegalArgumentException(duplicateMsg)));
                        } else {
                            log.error("Database error during join for player {} in game {}: {}", username, gameId, errorMessage);
                            resultHandler.handle(Future.failedFuture(ar.cause()));
                        }
                    }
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
                        try {
                            // ✅ Vérifier que le résultat n'est pas vide
                            if (ar.result().size() == 0) {
                                log.warn("No result returned for getNextPlayerOrder with gameId: {}", gameId);
                                resultHandler.handle(Future.succeededFuture(1)); // Premier joueur
                                return;
                            }

                            Row row = ar.result().iterator().next();
                            Integer maxOrder = row.getInteger("max_order");

                            // ✅ Gérer le cas où max_order est null
                            int nextOrder = (maxOrder != null ? maxOrder : 0) + 1;

                            log.debug("Next player order for game {}: {}", gameId, nextOrder);
                            resultHandler.handle(Future.succeededFuture(nextOrder));

                        } catch (Exception e) {
                            log.error("Error processing getNextPlayerOrder result for game {}: {}", gameId, e.getMessage(), e);
                            resultHandler.handle(Future.failedFuture(e));
                        }

                    } else {
                        log.error("Failed to get next player order for game {}: {}", gameId, ar.cause().getMessage());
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
