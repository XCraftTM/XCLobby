package dev.xcrafttm.xclobby.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public final class MinecraftPinger {

    public record PingResult(boolean reachable, int onlinePlayers, int maxPlayers, String version, String motd, long latencyMs) {
        public static final PingResult OFFLINE = new PingResult(false, 0, 0, "", "", -1L);
    }

    private static final int PING_PROTOCOL_VERSION = 777;

    private MinecraftPinger() {
    }

    public static PingResult ping(String address, int timeoutMs) {
        if (address == null || address.isBlank()) {
            return PingResult.OFFLINE;
        }

        HostPort hostPort = parseAddress(address.trim());
        if (hostPort == null) {
            return PingResult.OFFLINE;
        }

        int effectiveTimeout = Math.max(300, timeoutMs);
        long startNanos = System.nanoTime();

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hostPort.host(), hostPort.port()), effectiveTimeout);
            socket.setSoTimeout(effectiveTimeout);

            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            // Handshake packet (packet id 0x00, next state = 1 [STATUS])
            ByteArrayOutputStream handshakePayload = new ByteArrayOutputStream();
            writeVarInt(handshakePayload, 0x00);
            writeVarInt(handshakePayload, PING_PROTOCOL_VERSION);
            writeString(handshakePayload, hostPort.host());
            handshakePayload.write((hostPort.port() >>> 8) & 0xFF);
            handshakePayload.write(hostPort.port() & 0xFF);
            writeVarInt(handshakePayload, 1);

            writePacket(out, handshakePayload.toByteArray());

            // Status Request packet (packet id 0x00, empty payload)
            writePacket(out, new byte[]{0x00});
            out.flush();

            // Status Response packet
            readVarInt(in); // packet length
            int packetId = readVarInt(in);
            if (packetId != 0x00) {
                return PingResult.OFFLINE;
            }

            int jsonLength = readVarInt(in);
            if (jsonLength <= 0 || jsonLength > 262_144) {
                return PingResult.OFFLINE;
            }

            byte[] jsonBytes = in.readNBytes(jsonLength);
            if (jsonBytes.length != jsonLength) {
                return PingResult.OFFLINE;
            }

            long latencyMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            return parseStatusJson(new String(jsonBytes, StandardCharsets.UTF_8), latencyMs);
        } catch (IOException | RuntimeException ignored) {
            return PingResult.OFFLINE;
        }
    }

    private static PingResult parseStatusJson(String json, long latencyMs) {
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) {
            return PingResult.OFFLINE;
        }
        JsonObject root = parsed.getAsJsonObject();

        int online = 0;
        int max = 0;
        if (root.has("players") && root.get("players").isJsonObject()) {
            JsonObject players = root.getAsJsonObject("players");
            if (players.has("online") && players.get("online").isJsonPrimitive()) {
                online = players.get("online").getAsInt();
            }
            if (players.has("max") && players.get("max").isJsonPrimitive()) {
                max = players.get("max").getAsInt();
            }
        }

        String version = "";
        if (root.has("version") && root.get("version").isJsonObject()) {
            JsonObject versionObj = root.getAsJsonObject("version");
            if (versionObj.has("name") && versionObj.get("name").isJsonPrimitive()) {
                version = versionObj.get("name").getAsString();
            }
        }

        String motd = "";
        if (root.has("description")) {
            motd = extractPlainText(root.get("description"));
        }

        return new PingResult(true, online, max, version, motd, latencyMs);
    }

    private static String extractPlainText(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            StringBuilder sb = new StringBuilder();
            if (obj.has("text") && obj.get("text").isJsonPrimitive()) {
                sb.append(obj.get("text").getAsString());
            }
            if (obj.has("extra") && obj.get("extra").isJsonArray()) {
                for (JsonElement child : obj.getAsJsonArray("extra")) {
                    sb.append(extractPlainText(child));
                }
            }
            return sb.toString();
        }
        return "";
    }

    private record HostPort(String host, int port) {
    }

    private static HostPort parseAddress(String address) {
        int lastColon = address.lastIndexOf(':');
        if (lastColon <= 0 || lastColon == address.length() - 1) {
            return new HostPort(address, 25565);
        }
        String host = address.substring(0, lastColon).replace("[", "").replace("]", "");
        try {
            int port = Integer.parseInt(address.substring(lastColon + 1));
            if (port < 1 || port > 65535) {
                return null;
            }
            return new HostPort(host, port);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void writePacket(DataOutputStream out, byte[] payload) throws IOException {
        ByteArrayOutputStream framed = new ByteArrayOutputStream(payload.length + 5);
        writeVarInt(framed, payload.length);
        framed.write(payload);
        out.write(framed.toByteArray());
    }

    private static void writeString(ByteArrayOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, bytes.length);
        out.write(bytes);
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
