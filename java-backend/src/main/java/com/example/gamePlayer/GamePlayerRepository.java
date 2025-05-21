package com.example.gamePlayer;

import com.example.database.DatabaseClient;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonObject;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Tuple;

import java.time.LocalDateTime;

public class GamePlayerRepository {

    // Database connection pool
    private final JDBCPool jdbcPool;

    public GamePlayerRepository() {
        this.jdbcPool = DatabaseClient.getInstance();
    }

    public void joinGame(String gameId, String userId, String username, Handler<AsyncResult<JsonObject>> resultHandler) {

        // Prepare the object GamePlayerModel
        GamePlayerModel gamePlayerModel = GamePlayerModel.builder()
                .gameId(gameId)
                .userId(userId)
                .joinedAt(LocalDateTime.now())
                .build();

        // Prepare the SQL statement
        String sql = "INSERT INTO game_players (game_id, user_id, joined_at) " +
                "VALUES (?, ?, ?)";

        // Execute insert query
        jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(
                        gamePlayerModel.getGameId(),
                        gamePlayerModel.getUserId(),
                        gamePlayerModel.getJoinedAt()
                ), ar -> {
                    if (ar.succeeded()) {
                        JsonObject response = new JsonObject();
                        response.put("message", username + " joined the game successfully");
                        response.put("userId", gamePlayerModel.getUserId());
                        response.put("username", username);
                        response.put("gameId", gamePlayerModel.getGameId());
                        resultHandler.handle(Future.succeededFuture(response));
                    } else {
                        resultHandler.handle(Future.failedFuture(ar.cause()));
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

}
