package com.finprooop.leaderboard;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

public final class ScoreServer {
    private record Score(String mode, String version, String name, long millis) {
        String line() { return String.join("\t",mode,version,name,Long.toString(millis)); }
    }

    private final Path file;
    private final byte[] groupCode;
    private List<Score> scores = new ArrayList<>();

    private ScoreServer(Path file, String code) throws IOException {
        this.file = file.toAbsolutePath();
        groupCode = code.getBytes(StandardCharsets.UTF_8);
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file)) {
                String[] fields = line.split("\t",-1);
                scores.add(new Score(fields[0],fields[1],fields[2],Long.parseLong(fields[3])));
            }
        }
    }

    public static void main(String[] args) throws IOException {
        String code = System.getenv("YEEZKI_GROUP_CODE");
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Set YEEZKI_GROUP_CODE");
        Map<String,String> env = System.getenv();
        ScoreServer app = new ScoreServer(Path.of(env.getOrDefault("YEEZKI_SCORE_FILE","scores.tsv")),code);
        HttpServer server = HttpServer.create(new InetSocketAddress(
            env.getOrDefault("YEEZKI_BIND","127.0.0.1"),Integer.parseInt(env.getOrDefault("PORT","8080"))),16);
        server.createContext("/scores",app::handle);
        server.start();
        System.out.println("YEEZKI leaderboard listening on "+server.getAddress());
    }

    private synchronized void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                if (!"/scores".equals(exchange.getRequestURI().getPath())) { reply(exchange,404,"Not found"); return; }
                Map<String,String> query = fields(exchange.getRequestURI().getRawQuery());
                String mode = query.getOrDefault("mode","");
                String version = query.getOrDefault("version","");
                if (!(mode.equals("solo") || mode.equals("coop")) || !version.matches("[0-9]{1,4}")) {
                    reply(exchange,400,"Invalid mode or version"); return;
                }
                switch (exchange.getRequestMethod()) {
                    case "GET" -> {}
                    case "POST" -> {
                        byte[] body = exchange.getRequestBody().readNBytes(1025);
                        if (body.length > 1024) { reply(exchange,413,"Request too large"); return; }
                        Map<String,String> form = fields(new String(body,StandardCharsets.UTF_8));
                        if (!MessageDigest.isEqual(groupCode,form.getOrDefault("code","").getBytes(StandardCharsets.UTF_8))) {
                            reply(exchange,403,"Incorrect group code"); return;
                        }
                        String name = form.getOrDefault("name","").trim();
                        long millis = Long.parseLong(form.getOrDefault("millis",""));
                        if (!name.matches("[A-Za-z0-9 _-]{1,24}") || millis < 1 || millis > 86_400_000) {
                            reply(exchange,400,"Invalid score"); return;
                        }
                        saveBest(new Score(mode,version,name,millis));
                    }
                    default -> { reply(exchange,405,"Method not allowed"); return; }
                }
                List<Score> top = scores.stream().filter(s -> s.mode.equals(mode) && s.version.equals(version))
                    .sorted(Comparator.comparingLong(Score::millis)).limit(10).toList();
                StringBuilder output = new StringBuilder();
                for (int i=0;i<top.size();i++) {
                    Score s = top.get(i);
                    output.append(String.format(Locale.ROOT,"%d. %s   %02d:%02d.%03d%n",
                        i+1,s.name,s.millis/60000,s.millis/1000%60,s.millis%1000));
                }
                reply(exchange,200,output.toString());
            } catch (IllegalArgumentException error) {
                reply(exchange,400,"Invalid request");
            }
        }
    }

    private void saveBest(Score score) throws IOException {
        List<Score> updated = new ArrayList<>(scores);
        for (Score previous : scores) {
            if (!previous.mode.equals(score.mode) || !previous.version.equals(score.version)
                || !previous.name.equalsIgnoreCase(score.name)) continue;
            if (previous.millis <= score.millis) return;
            updated.remove(previous);
            break;
        }
        updated.add(score);
        Path temp = Files.createTempFile(file.getParent(),"yeezki-scores-",".tmp");
        try {
            Files.write(temp,updated.stream().map(Score::line).toList());
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            scores = updated;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static Map<String,String> fields(String encoded) {
        Map<String,String> parsed = new HashMap<>();
        if (encoded != null) for (String field : encoded.split("&")) {
            String[] pair = field.split("=",2);
            if (pair.length == 2) parsed.put(pair[0],URLDecoder.decode(pair[1],StandardCharsets.UTF_8));
        }
        return parsed;
    }

    private static void reply(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type","text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status,bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
