package dev.xcrafttm.xclobby.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import dev.xcrafttm.xclobby.model.ServerPowerState;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class CalagopusClientTest {

    @Test
    void parsesCalagopusAndPterodactylStateResponses() {
        assertEquals(ServerPowerState.RUNNING, CalagopusClient.parseStateResponse("{\"resources\":{\"state\":\"running\",\"uptime\":100}}"));
        assertEquals(ServerPowerState.STARTING, CalagopusClient.parseStateResponse("{\"resources\":{\"state\":\"starting\"}}"));
        assertEquals(ServerPowerState.STOPPING, CalagopusClient.parseStateResponse("{\"resources\":{\"state\":\"stopping\"}}"));
        assertEquals(ServerPowerState.OFFLINE, CalagopusClient.parseStateResponse("{\"resources\":{\"state\":\"offline\"}}"));
        assertEquals(ServerPowerState.RUNNING, CalagopusClient.parseStateResponse("{\"attributes\":{\"current_state\":\"running\"}}"));
        assertEquals(ServerPowerState.UNKNOWN, CalagopusClient.parseStateResponse("invalid"));
    }

    @Test
    void callsCalagopusResourcesAndPowerEndpoints() throws IOException {
        AtomicReference<String> seenAuth = new AtomicReference<>();
        AtomicReference<String> seenPowerBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/client/servers/abc12345/resources", exchange -> {
            seenAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] resp = "{\"resources\":{\"state\":\"starting\",\"memory_bytes\":1024}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.createContext("/api/client/servers/abc12345/power", exchange -> {
            seenPowerBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.createContext("/api/client/servers/denied/power", exchange -> {
            byte[] resp = "{\"errors\":[\"missing permission control.start\"]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(403, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            CalagopusClient client = new CalagopusClient(baseUrl, "test-token-123", 3000L);

            ServerPowerState state = client.fetchState("abc12345").join();
            assertEquals(ServerPowerState.STARTING, state);
            assertEquals("Bearer test-token-123", seenAuth.get());

            CalagopusClient.PowerResult ok = client.sendPowerAction("abc12345", "start").join();
            assertTrue(ok.success());
            assertEquals(200, ok.statusCode());
            assertEquals("{\"action\":\"start\"}", seenPowerBody.get());

            CalagopusClient.PowerResult denied = client.sendPowerAction("denied", "start").join();
            assertFalse(denied.success());
            assertEquals(403, denied.statusCode());
            assertEquals("missing permission control.start", denied.error());
        } finally {
            server.stop(0);
        }
    }
}
