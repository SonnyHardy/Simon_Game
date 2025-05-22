package com.example.http;

import io.vertx.core.AsyncResult;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.util.NoSuchElementException;

public class ErrorHandler {

    public void handleError(AsyncResult<JsonObject> res, RoutingContext ctx) {
        if (res.cause() instanceof NoSuchElementException) {
            ctx.response()
                    .setStatusCode(404)
                    .end(new JsonObject().put("errorMsg", res.cause().getMessage()).encodePrettily());

        } else if (res.cause() instanceof IllegalArgumentException) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("errorMsg", res.cause().getMessage()).encodePrettily());

        } else if (res.cause() instanceof RuntimeException) {
            ctx.response()
                    .setStatusCode(409)
                    .end(new JsonObject().put("errorMsg", res.cause().getMessage()).encodePrettily());

        } else {
            ctx.response()
                    .setStatusCode(500)
                    .end(new JsonObject().put("errorMsg", "Internal server error").encodePrettily());
        }
    }
}
