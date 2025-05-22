package com.example.gamePlayer;

import com.example.http.ErrorHandler;
import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import lombok.extern.slf4j.Slf4j;

import java.util.NoSuchElementException;

@Slf4j
public class GamePlayerController implements HttpController {

    private final GamePlayerService gamePlayerService;
    private final EventBus eventBus;

    public GamePlayerController(Vertx vertx) {
        this.eventBus = vertx.eventBus();
        this.gamePlayerService = new GamePlayerService();
    }

    @Override
    public void registerRoutes(Router router) {
        router.post("/api/games/join").handler(this::handleJoinGame);
    }

    public void handleJoinGame(RoutingContext ctx) {

        // We need to get the userId and inviteCode from the body
        String userId = ctx.body().asJsonObject().getString("userId");
        String inviteCode = ctx.body().asJsonObject().getString("inviteCode");

        if (userId == null || inviteCode == null) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("errorMsg", "Missing required fields: userId or inviteCode").encodePrettily());
        }

        if (inviteCode != null && !inviteCode.matches("^[0-9]{6}$")) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("errorMsg", "Invalid invite code").encodePrettily());
        }

        int inviteCodeInt = inviteCode != null ? Integer.parseInt(inviteCode) : 0;

        gamePlayerService.joinGame(userId, inviteCodeInt, res -> {
            if (res.succeeded()) {
                ctx.response().setStatusCode(200).end(res.result().encodePrettily());
                log.debug("Player {} joined game {}", userId, res.result().getString("gameId"));

                // Publish the joined object to the event bus
                eventBus.publish("game.join", res.result());

            } else {
                ErrorHandler errorHandler = new ErrorHandler();
                log.error("Error joining game with invite code: {}", inviteCode, res.cause());
                errorHandler.handleError(res, ctx);
            }
        });
    }


}
