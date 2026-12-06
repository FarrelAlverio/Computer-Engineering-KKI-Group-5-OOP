package com.finprooop.game;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

final class Leaderboard {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5)).build();

    static CompletableFuture<HttpResponse<String>> request(String mode, long millis, String name, String code) {
        try {
            String base = System.getProperty("finpro.leaderboardUrl",
                System.getenv().getOrDefault("YEEZKI_LEADERBOARD_URL","http://localhost:8080"));
            HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create(base.replaceAll("/+$","")+"/scores?mode="+mode+"&version=1"))
                .timeout(Duration.ofSeconds(8));
            if (name != null) {
                request.header("Content-Type","application/x-www-form-urlencoded");
                request.POST(HttpRequest.BodyPublishers.ofString(
                    "name="+URLEncoder.encode(name,StandardCharsets.UTF_8)+"&code="+
                    URLEncoder.encode(code,StandardCharsets.UTF_8)+"&millis="+millis));
            }
            return CLIENT.sendAsync(request.build(),HttpResponse.BodyHandlers.ofString());
        } catch (IllegalArgumentException error) {
            return CompletableFuture.failedFuture(error);
        }
    }
}
