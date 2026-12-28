package Shop;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Local practice shop for JMeter. Run: java Shop.java */
public class Shop {
    static final Map<String, List<Integer>> carts = new ConcurrentHashMap<>();
    static final Object orderLock = new Object();
    static final String[] ITEMS = {"apple", "banana", "mango", "orange", "grape", "papaya"};

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 200);
        server.createContext("/", Shop::handle);
        server.setExecutor(Executors.newFixedThreadPool(50));
        server.start();
        System.out.println("Shop running at http://localhost:8080  (Ctrl+C to stop)");
    }

    static void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            ex.getRequestBody().readAllBytes();

            if (path.equals("/login") && method.equals("POST")) {
                pause(80);
                String token = UUID.randomUUID().toString();
                carts.put(token, new CopyOnWriteArrayList<>());
                send(ex, 200, "{\"token\":\"" + token + "\"}");
            } else if (path.equals("/search")) {
                pause(40);
                String word = q.getOrDefault("q", "");
                StringJoiner out = new StringJoiner(",", "{\"results\":[", "]}");
                for (int i = 0; i < ITEMS.length; i++)
                    if (ITEMS[i].contains(word))
                        out.add("{\"id\":" + (i + 1) + ",\"name\":\"" + ITEMS[i] + "\"}");
                send(ex, 200, out.toString());
            } else if (path.equals("/product")) {
                pause(30);
                int id = Integer.parseInt(q.get("id"));
                send(ex, 200, "{\"id\":" + id + ",\"name\":\"" + ITEMS[id - 1] + "\"}");
            } else if (path.equals("/cart") || path.equals("/checkout")) {
                String auth = ex.getRequestHeaders().getFirst("Authorization");
                List<Integer> cart = auth == null ? null : carts.get(auth.replace("Bearer ", ""));
                if (cart == null) {
                    send(ex, 401, "{\"error\":\"login required\"}");
                } else if (path.equals("/cart")) {
                    pause(60);
                    if (method.equals("POST")) cart.add(Integer.parseInt(q.get("id")));
                    send(ex, 200, "{\"items\":" + cart + "}");
                } else if (!method.equals("POST") || cart.isEmpty()) {
                    send(ex, 400, "{\"error\":\"use POST with a non-empty cart\"}");
                } else {
                    synchronized (orderLock) { pause(500); }
                    cart.clear();
                    send(ex, 200, "{\"status\":\"ORDER_PLACED\",\"orderId\":\"" + UUID.randomUUID() + "\"}");
                }
            } else {
                send(ex, 404, "{\"error\":\"not found\"}");
            }
        } catch (Exception e) {
            send(ex, 500, "{\"error\":\"bad request\"}");
        }
    }

    static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            m.put(kv[0], kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    static void pause(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }
}