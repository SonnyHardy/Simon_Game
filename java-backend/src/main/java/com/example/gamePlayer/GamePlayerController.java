package com.example.gamePlayer;

import com.example.http.ErrorHandler;
import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GamePlayerController implements HttpController {

    private final GamePlayerService gamePlayerService;
    private final EventBus eventBus;
    private final ErrorHandler errorHandler = new ErrorHandler();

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

            // If userId or inviteCode is null, return a 400 error
            errorHandler.handleError(400, ctx, "Missing required fields: userId or inviteCode");
            return;
        }

        // Validate the inviteCode format (number with 6 digits)
        if (!inviteCode.matches("^[0-9]{6}$")) {

            // If inviteCode is not valid, return a 400 error
            errorHandler.handleError(400, ctx, "Invalid invite code");
            return;
        }

        int inviteCodeInt = Integer.parseInt(inviteCode);

        gamePlayerService.joinGame(userId, inviteCodeInt, res -> {
            if (res.succeeded()) {
                ctx.response().setStatusCode(200).end(res.result().encodePrettily());
                log.debug("Player {} joined game {}", userId, res.result().getString("gameId"));

                // Publish the joined object to the event bus
                eventBus.publish("game.join", res.result());

            } else {
                log.error("Error joining game with invite code: {}", inviteCode, res.cause());
                // Handle the error using the ErrorHandler
                errorHandler.handleError(res, ctx);
            }
        });
    }


}
