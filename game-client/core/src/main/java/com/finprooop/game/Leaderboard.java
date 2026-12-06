package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;

final class Leaderboard {
    record Response(int statusCode, String body) {}

    static void request(String mode, long millis, String name, String code, BiConsumer<Response, Throwable> result) {
        String base = System.getProperty("finpro.leaderboardUrl",
            "http://localhost:8080");
        var request = new Net.HttpRequest(name == null ? "GET" : "POST");
        request.setUrl(base.replaceAll("/+$", "") + "/scores?mode=" + mode + "&version=1");
        request.setTimeOut(8000);
        if (name != null) {
            request.setHeader("Content-Type", "application/x-www-form-urlencoded");
            request.setContent("name=" + URLEncoder.encode(name, StandardCharsets.UTF_8)
                + "&code=" + URLEncoder.encode(code, StandardCharsets.UTF_8) + "&millis=" + millis);
        }
        Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
            public void handleHttpResponse(Net.HttpResponse response) {
                result.accept(new Response(response.getStatus().getStatusCode(), response.getResultAsString()), null);
            }
            public void failed(Throwable error) { result.accept(null, error); }
            public void cancelled() { result.accept(null, new IllegalStateException("Request cancelled")); }
        });
    }
}
