package com.cobbleserverutils.economy;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Function;

/** Server-only transport shared by Fabric and NeoForge. */
final class AdminHttp implements AutoCloseable {
    private static final Gson JSON = new Gson();
    private static final System.Logger LOG = System.getLogger("CobbleGacha/Admin");
    private static final int MAX_BODY = 131072;
    private final HttpServer server;
    private final ExecutorService workers;
    private final byte[] authorization;
    private final AdminAccounts accounts;
    private final Executor minecraft;
    private final Function<BankServer52.Request, CompletableFuture<?>> run;

    static AdminHttp open(Path config, Executor minecraft, Function<BankServer52.Request, CompletableFuture<?>> run) {
        try {
            var settings = BankStore67.settings(config);
            if (!Boolean.parseBoolean(settings.getProperty("web.enabled", "false"))) return null;
            int port = Integer.parseInt(settings.getProperty("web.port", "8765"));
            String token = System.getenv("COBBLEGACHA_WEB_TOKEN");
            var accounts = new AdminAccounts(config);
            if (port < 1 || port > 65535 || (token != null && !token.isBlank() && !token.matches("[A-Za-z0-9_-]{32,128}"))
                || ((token == null || token.isBlank()) && !accounts.hasEnabled())) {
                throw new IllegalArgumentException("Set web.port and a random COBBLEGACHA_WEB_TOKEN of at least 32 URL-safe characters");
            }
            AdminHttp panel = new AdminHttp(port, token, accounts, minecraft, run);
            LOG.log(System.Logger.Level.INFO, "Admin panel listening on http://127.0.0.1:" + port);
            return panel;
        } catch (Exception | LinkageError e) {
            LOG.log(System.Logger.Level.ERROR, "Admin panel could not start", e);
            return null;
        }
    }

    private AdminHttp(int port, String token, AdminAccounts accounts, Executor minecraft,
                      Function<BankServer52.Request, CompletableFuture<?>> run) throws IOException {
        this.minecraft = minecraft;
        this.run = run;
        this.accounts = accounts;
        authorization = token == null || token.isBlank() ? null : ("Bearer " + token).getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 16);
        workers = new ThreadPoolExecutor(4, 4, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16), task -> {
            Thread thread = new Thread(task, "CobbleGacha web admin");
            thread.setDaemon(true);
            return thread;
        }, new ThreadPoolExecutor.DiscardPolicy());
        server.setExecutor(workers);
        server.createContext("/", this::handle);
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var headers = exchange.getResponseHeaders();
            headers.set("Cache-Control", "no-store");
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("X-Frame-Options", "DENY");
            headers.set("Referrer-Policy", "no-referrer");
            headers.set("Content-Security-Policy",
                "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (path.equals("/api/bank") || path.equals("/api/banners") || path.equals("/api/control")
                || path.equals("/api/events") || path.equals("/api/simulator") || path.equals("/api/login") || path.equals("/api/logout") || path.equals("/api/accounts")) {
                if (!method.equals("POST")) { error(exchange, 405, "Use POST"); return; }
                api(exchange, path);
                return;
            }
            if (!method.equals("GET")) { error(exchange, 405, "Use GET"); return; }
            switch (path) {
                case "/" -> asset(exchange, "index.html", "text/html");
                case "/app.js" -> asset(exchange, "app.js", "text/javascript");
                case "/style.css" -> asset(exchange, "style.css", "text/css");
                default -> error(exchange, 404, "Page not found");
            }
        }
    }

    private void api(HttpExchange exchange, String path) throws IOException {
        var headers = exchange.getRequestHeaders();
        String supplied = headers.getFirst("Authorization");
        String identity = authorization != null && supplied != null && MessageDigest.isEqual(authorization, supplied.getBytes(StandardCharsets.UTF_8))
            ? "recovery-token" : accounts.identity(supplied);
        if (!path.equals("/api/login") && identity == null) {
            error(exchange, 401, "Sign in again. Your session is missing, expired or revoked.");
            return;
        }
        String type = headers.getFirst("Content-Type");
        if (type == null || !type.split(";", 2)[0].strip().toLowerCase(Locale.ROOT).equals("application/json")) {
            error(exchange, 415, "Expected application/json");
            return;
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
        if (body.length > MAX_BODY) { error(exchange, 413, "Request is too large"); return; }
        try {
            String payload = new String(body, StandardCharsets.UTF_8);
            if (path.equals("/api/login")) {
                if (body.length > 4096) { error(exchange, 413, "Sign-in request is too large"); return; }
                try { json(exchange, 200, accounts.login(JSON.fromJson(payload, AdminAccounts.Login.class), exchange.getRemoteAddress().getAddress().getHostAddress())); }
                catch (AdminAccounts.Denied e) { error(exchange, 401, e.getMessage()); }
                catch (AdminAccounts.Limited e) { error(exchange, 429, e.getMessage()); }
                catch (Exception e) { error(exchange, 503, "Sign-in unavailable. Check server configuration."); }
                return;
            }
            if (path.equals("/api/logout")) { accounts.logout(supplied); json(exchange, 200, Map.of("message", "Signed out")); return; }
            if (path.equals("/api/accounts")) {
                try { json(exchange, 200, accounts.run(JSON.fromJson(payload, AdminAccounts.Request.class), identity)); }
                catch (IllegalArgumentException e) { error(exchange, 409, e.getMessage()); }
                catch (Exception e) { error(exchange, 503, "Could not save admin accounts. Check the server log."); }
                return;
            }
            CompletableFuture<?> result;
            if(path.equals("/api/events")||path.equals("/api/simulator")){
                result=new CompletableFuture<>();var pending=result;String actor=identity;String handler=path.equals("/api/events")?"EventManager":"BannerSimulation";
                minecraft.execute(()->{if(pending.isDone())return;try{Object value=Class.forName("com.cobbleserverutils.machine."+handler).getMethod("web",String.class,String.class).invoke(null,payload,actor);if(value instanceof CompletableFuture<?> future)future.whenComplete((v,error)->{if(error==null)((CompletableFuture<Object>)pending).complete(v);else pending.completeExceptionally(error);});else((CompletableFuture<Object>)pending).complete(value);}catch(Exception error){pending.completeExceptionally(error.getCause()==null?error:error.getCause());}});
            } else if (path.equals("/api/control")) {
                var request = JSON.fromJson(payload, AdminControl.Request.class);
                result = new CompletableFuture<>();
                var pending = result;
                minecraft.execute(() -> {
                    if (pending.isDone()) return;
                    try { ((CompletableFuture<Object>)pending).complete(AdminControl.run(request)); }
                    catch (Exception e) { pending.completeExceptionally(e); }
                });
            } else if (path.equals("/api/banners")) {
                var request = JSON.fromJson(payload, AdminBanners.Request.class);
                result = banners(request);
            } else {
                var request = JSON.fromJson(payload, BankServer52.Request.class);
                if (request == null) throw new IllegalArgumentException("Missing request");
                request.admin = true;
                BankServer52.validate(request);
                result = run.apply(request);
            }
            try {
                json(exchange, 200, result.get(12, TimeUnit.SECONDS));
            } catch (TimeoutException e) {
                result.cancel(false);
                error(exchange, 503, "Server response timed out. Refresh to check whether the action was saved.");
            }
        } catch (JsonParseException | IllegalArgumentException e) {
            error(exchange, 400, "Invalid request");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IllegalArgumentException) {
                error(exchange, 409, cause.getMessage());
            } else {
                LOG.log(System.Logger.Level.WARNING, "Web admin request failed", cause);
                error(exchange, 503, "Admin action unavailable. Check the server log.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private CompletableFuture<?> banners(AdminBanners.Request request) {
        var result = new CompletableFuture<>();
        minecraft.execute(() -> {
            if (result.isDone()) return;
            try { result.complete(AdminBanners.run(request)); }
            catch (RuntimeException e) { result.completeExceptionally(e); }
        });
        return result;
    }

    private static void asset(HttpExchange exchange, String name, String type) throws IOException {
        try (var resource = AdminHttp.class.getResourceAsStream("/cobblegacha-web/" + name)) {
            if (resource == null) { error(exchange, 404, "Asset not found"); return; }
            send(exchange, 200, type, resource.readAllBytes());
        }
    }

    private static void error(HttpExchange exchange, int status, String message) throws IOException {
        json(exchange, status, Map.of("error", message));
    }

    private static void json(HttpExchange exchange, int status, Object value) throws IOException {
        send(exchange, status, "application/json", JSON.toJson(value).getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }

    @Override public void close() {
        server.stop(0);
        workers.shutdownNow();
    }
}
