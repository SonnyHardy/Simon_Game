package com.example.gamePlayer;

import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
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
        router.post("/api/games/:gameId").handler(this::handleJoinGame);
    }

    public void handleJoinGame(RoutingContext ctx) {
        // We need to get the gameId from the path
        String gameId = ctx.pathParam("gameId");
        // We need to get the userId and inviteCode from the body
        String userId = ctx.body().asJsonObject().getString("userId");
        String inviteCode = ctx.body().asJsonObject().getString("inviteCode");

        if (gameId == null || userId == null || inviteCode == null) {
            ctx.response()
                    .setStatusCode(400)
                    .end("Missing required fields: gameId, userId or inviteCode");
        }

        if (inviteCode != null && !inviteCode.matches("^[0-9]{6}$")) {
            ctx.response()
                    .setStatusCode(400)
                    .end("Invalid invite code");
        }

        int inviteCodeInt = inviteCode != null ? Integer.parseInt(inviteCode) : 0;

        gamePlayerService.joinGame(gameId, userId, inviteCodeInt, res -> {
            if (res.succeeded()) {
                ctx.response().setStatusCode(200).end(res.result().encodePrettily());
                log.debug("Player {} joined game {}", userId, gameId);

                // Publish the joined object to the event bus
                eventBus.publish("game.join", res.result());

            } else {
                if (res.cause() instanceof NoSuchElementException) ctx.response().setStatusCode(404).end(res.cause().getMessage());
                else if (res.cause() instanceof IllegalArgumentException) ctx.response().setStatusCode(400).end(res.cause().getMessage());
                else if (res.cause() instanceof RuntimeException) ctx.response().setStatusCode(409).end(res.cause().getMessage());

                else ctx.response().setStatusCode(500).end("Failed to create game: " + res.cause());
            }
        });
    }


}
