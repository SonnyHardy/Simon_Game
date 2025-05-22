package com.example.http;

import io.vertx.core.AsyncResult;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.util.NoSuchElementException;

/**
 * ErrorHandler class to handle different types of errors in the application.
 * It provides methods to handle errors based on the type of exception or status code.
 */
public class ErrorHandler {


    // Handle errors based on the type of exception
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

    // Handle errors based on the status code and message
    public void handleError(int statusCode, RoutingContext ctx, String message) {
        ctx.response()
                .setStatusCode(statusCode)
                .end(new JsonObject().put("errorMsg", message).encodePrettily());
    }
}
