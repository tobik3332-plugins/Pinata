package cz.pinata.discord;

import cz.pinata.PinataPlugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public final class DiscordWebhookService {

    private final PinataPlugin plugin;
    private final HttpClient client = HttpClient.newHttpClient();

    public DiscordWebhookService(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    public void sendMessage(String content) {
        String url = plugin.configManager().cfg().getString("discord.webhook-url", "");
        if (url == null || url.isBlank()) return;

        String username = plugin.configManager().cfg().getString("discord.username", "Pinata Bot");
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        String json = "{\"username\":\"" + username + "\",\"content\":\"" + escaped + "\"}";

        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                        .build();
                client.send(request, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ex) {
                plugin.getLogger().warning("Nepodarilo se odeslat Discord webhook: " + ex.getMessage());
            }
        });
    }
}
