package datealive;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sends a request to the AI service on a background thread, so the game never waits for it.
 *
 * Uses Java's basic HttpURLConnection on purpose: it is part of every Java runtime, including the one the Minecraft
 * launcher ships.
 */
public final class AiHttp {
    private AiHttp() {}

    /** status is the HTTP status (-1 if the service could not be reached; then error says why). */
    public record Result(int status, String body, String error) {}

    private static final AtomicInteger THREADS = new AtomicInteger();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread t = new Thread(runnable, "datealive-ai-" + THREADS.incrementAndGet());
        t.setDaemon(true);
        return t;
    });

    public static CompletableFuture<Result> post(AiRequests.HttpCall call, int timeoutSeconds) {
        return CompletableFuture.supplyAsync(() -> postNow(call, timeoutSeconds), EXECUTOR);
    }

    /** Sends and waits. Never throws: every failure comes back as a Result with status -1. */
    public static Result postNow(AiRequests.HttpCall call, int timeoutSeconds) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(call.url()).toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(timeoutSeconds * 1000);
            for (Map.Entry<String, String> h : call.headers().entrySet()) connection.setRequestProperty(h.getKey(), h.getValue());
            // Not streamed on purpose: in streaming mode Java hides the body of a 401 answer ("invalid API key"), and that
            // explanation is exactly what someone setting up the key needs to see.
            byte[] body = call.body().getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int status = connection.getResponseCode();
            InputStream in = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new Result(status, in == null ? "" : readAll(in), null);
        } catch (java.net.SocketTimeoutException e) {
            return new Result(-1, "", "no answer within " + timeoutSeconds + " seconds");
        } catch (IOException | IllegalArgumentException e) {
            return new Result(-1, "", "could not reach " + hostOf(call.url()) + " (" + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : ": " + AiRequests.shorten(e.getMessage())) + ")");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try (in) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
                if (buf.size() > 4_000_000) break;               // a chat answer is never this big
            }
            return buf.toString(StandardCharsets.UTF_8);
        }
    }

    private static String hostOf(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? url : host;
        } catch (IllegalArgumentException e) {
            return url;
        }
    }
}
