package dev.xcrafttm.xclobby.service;

import dev.xcrafttm.xclobby.config.LobbyConfig;
import dev.xcrafttm.xclobby.model.ServerPowerState;
import dev.xcrafttm.xclobby.model.ServerSnapshot;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class ServerStatusService {

    private final Logger logger;
    private final Map<String, ServerSnapshot> snapshots = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;
    private final ExecutorService workerPool;

    private volatile LobbyConfig config;
    private volatile CalagopusClient calagopusClient;
    private ScheduledFuture<?> pollTask;

    public ServerStatusService(Logger logger) {
        this.logger = logger;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "XCLobby-StatusPoller");
            thread.setDaemon(true);
            return thread;
        });
        this.workerPool = Executors.newFixedThreadPool(4, r -> {
            Thread thread = new Thread(r, "XCLobby-StatusWorker");
            thread.setDaemon(true);
            return thread;
        });
    }

    public synchronized void reconfigure(LobbyConfig newConfig) {
        this.config = newConfig;
        if (this.pollTask != null) {
            this.pollTask.cancel(false);
            this.pollTask = null;
        }

        if (newConfig.calagopus.enabled) {
            this.calagopusClient = new CalagopusClient(
                newConfig.calagopus.panelUrl,
                newConfig.calagopus.apiKey,
                newConfig.calagopus.requestTimeoutMs
            );
            if (!this.calagopusClient.isConfigured()) {
                this.logger.warning("[Calagopus] Enabled in config.yml, but panel-url or api-key is empty.");
            }
        } else {
            this.calagopusClient = null;
        }

        long intervalSeconds = Math.max(2, newConfig.switcher.pollIntervalSeconds);
        this.pollTask = this.scheduler.scheduleWithFixedDelay(this::pollAll, 0L, intervalSeconds, TimeUnit.SECONDS);
    }

    public ServerSnapshot getSnapshot(String serverId) {
        return this.snapshots.getOrDefault(serverId, ServerSnapshot.INITIAL);
    }

    public boolean canManagePower(LobbyConfig.ServerEntry entry) {
        CalagopusClient client = this.calagopusClient;
        return client != null
            && client.isConfigured()
            && entry.calagopusId != null
            && !entry.calagopusId.isBlank();
    }

    public CompletableFuture<CalagopusClient.PowerResult> sendPowerAction(LobbyConfig.ServerEntry entry, String action) {
        CalagopusClient client = this.calagopusClient;
        if (client == null || !client.isConfigured()) {
            return CompletableFuture.completedFuture(new CalagopusClient.PowerResult(false, 0, "Calagopus API disabled"));
        }

        return client.sendPowerAction(entry.calagopusId, action).whenComplete((result, error) -> {
            if (error == null && result != null && result.success()) {
                ServerPowerState optimistic = "start".equalsIgnoreCase(action)
                    ? ServerPowerState.STARTING
                    : "stop".equalsIgnoreCase(action) ? ServerPowerState.STOPPING : ServerPowerState.UNKNOWN;
                this.snapshots.compute(entry.id, (id, existing) -> {
                    ServerSnapshot base = existing != null ? existing : ServerSnapshot.INITIAL;
                    return new ServerSnapshot(
                        optimistic,
                        "start".equalsIgnoreCase(action) ? false : base.pingReachable(),
                        base.onlinePlayers(),
                        base.maxPlayers(),
                        base.version(),
                        base.motd(),
                        base.latencyMs(),
                        System.currentTimeMillis()
                    );
                });
            }
        });
    }

    public void pollAll() {
        LobbyConfig currentConfig = this.config;
        if (currentConfig == null || currentConfig.switcher.servers == null) {
            return;
        }

        List<LobbyConfig.ServerEntry> entries = List.copyOf(currentConfig.switcher.servers);
        int pingTimeout = currentConfig.switcher.pingTimeoutMs;
        CalagopusClient client = this.calagopusClient;

        for (LobbyConfig.ServerEntry entry : entries) {
            if (entry == null || entry.id == null || entry.id.isBlank()) {
                continue;
            }
            this.workerPool.execute(() -> this.pollSingle(entry, pingTimeout, client));
        }
    }

    private void pollSingle(LobbyConfig.ServerEntry entry, int pingTimeout, CalagopusClient client) {
        MinecraftPinger.PingResult ping = MinecraftPinger.ping(entry.address, pingTimeout);
        ServerPowerState panelState = ServerPowerState.UNKNOWN;
        if (client != null && client.isConfigured() && entry.calagopusId != null && !entry.calagopusId.isBlank()) {
            panelState = client.fetchState(entry.calagopusId).join();
        }

        this.snapshots.put(entry.id, new ServerSnapshot(
            panelState,
            ping.reachable(),
            ping.onlinePlayers(),
            ping.maxPlayers(),
            ping.version(),
            ping.motd(),
            ping.latencyMs(),
            System.currentTimeMillis()
        ));
    }

    public synchronized void shutdown() {
        if (this.pollTask != null) {
            this.pollTask.cancel(true);
            this.pollTask = null;
        }
        this.scheduler.shutdownNow();
        this.workerPool.shutdownNow();
    }
}
