package dev.xcrafttm.xclobby.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MinecraftPingerTest {

    @Test
    void pingsMockMinecraftStatusServer() throws Exception {
        try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            int port = listener.getLocalPort();
            Thread serverThread = new Thread(() -> {
                try (Socket client = listener.accept()) {
                    DataInputStream in = new DataInputStream(client.getInputStream());
                    DataOutputStream out = new DataOutputStream(client.getOutputStream());

                    int hsLen = readVarInt(in);
                    in.readNBytes(hsLen);
                    int reqLen = readVarInt(in);
                    in.readNBytes(reqLen);

                    String json = "{\"version\":{\"name\":\"Purpur 26.1.2\",\"protocol\":775},"
                        + "\"players\":{\"max\":20,\"online\":4},"
                        + "\"description\":{\"text\":\"Challenge Server\"}}";
                    byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);

                    ByteArrayOutputStream payload = new ByteArrayOutputStream();
                    writeVarInt(payload, 0x00);
                    writeVarInt(payload, jsonBytes.length);
                    payload.write(jsonBytes);

                    ByteArrayOutputStream packet = new ByteArrayOutputStream();
                    writeVarInt(packet, payload.size());
                    packet.write(payload.toByteArray());
                    out.write(packet.toByteArray());
                    out.flush();
                } catch (IOException ignored) {
                }
            });
            serverThread.start();

            MinecraftPinger.PingResult result = MinecraftPinger.ping("127.0.0.1:" + port, 2000);
            serverThread.join(3000L);

            assertTrue(result.reachable());
            assertEquals(4, result.onlinePlayers());
            assertEquals(20, result.maxPlayers());
            assertEquals("Purpur 26.1.2", result.version());
            assertEquals("Challenge Server", result.motd());
            assertTrue(result.latencyMs() >= 1L);
        }
    }

    @Test
    void returnsOfflineForClosedPort() {
        MinecraftPinger.PingResult result = MinecraftPinger.ping("127.0.0.1:1", 400);
        assertFalse(result.reachable());
    }

    private static void writeVarInt(ByteArrayOutputStream out, int value) {
        int v = value;
        while ((v & ~0x7F) != 0) {
            out.write((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        out.write(v);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int result = 0;
        int shift = 0;
        while (shift < 35) {
            int b = in.readUnsignedByte();
            result |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
            shift += 7;
        }
        throw new IOException("VarInt too big");
    }
}
