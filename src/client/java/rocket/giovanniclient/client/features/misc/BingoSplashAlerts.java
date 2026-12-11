package rocket.giovanniclient.client.features.misc;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.AbstractFeature;
import rocket.giovanniclient.client.util.Utils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.regex.Pattern;

public final class BingoSplashAlerts extends AbstractFeature {
    public static final Identifier SPLASH_ID = Identifier.fromNamespaceAndPath("giovanniclient", "bingo_splash");
    public static final int SPLASH_ANIMATION_TICKS = 80;
    private static final SoundEvent SPLASH_SOUND = SoundEvent.createVariableRangeEvent(SPLASH_ID);
    private static final URI FEED = URI.create("wss://api.bscmod.com/");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final long RETRY_DELAY_NANOS = Duration.ofSeconds(5).toNanos();
    private static final long IDLE_TIMEOUT_NANOS = Duration.ofMinutes(2).toNanos();
    private static final int MAX_MESSAGE_LENGTH = 16_384;
    private static final Pattern HUB_PATTERN = Pattern.compile("\\bhub\\s+#?(\\d+)\\b", Pattern.CASE_INSENSITIVE);

    private final MiscConfig config = ConfigManager.getConfig().miscConfig;
    private HttpClient httpClient;
    private FeedConnection connection;
    private long nextAttemptAt = System.nanoTime();

    @Override
    public void onTick(Minecraft client) {
        if (!config.BINGO_SPLASH_ALERTS || client.player == null) {
            onWorldUnload(client);
            return;
        }

        long now = System.nanoTime();
        if (connection == null) {
            if (now - nextAttemptAt >= 0) {
                if (httpClient == null) httpClient = HttpClient.newHttpClient();
                connection = new FeedConnection(client);
                connection.open();
            }
        } else if (connection.isClosed() || now - connection.lastKeepaliveAt >= IDLE_TIMEOUT_NANOS) {
            disconnect();
            nextAttemptAt = now + RETRY_DELAY_NANOS;
        }
    }

    @Override
    public void onWorldUnload(Minecraft client) {
        disconnect();
        nextAttemptAt = System.nanoTime();
    }

    public void shutdown() {
        disconnect();
        if (httpClient != null) httpClient.shutdownNow();
    }

    private void disconnect() {
        if (connection == null) return;
        connection.opening.thenAccept(socket -> {
            if (!socket.isInputClosed() && !socket.isOutputClosed()) {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "User requested disconnect")
                        .exceptionally(error -> {
                            socket.abort();
                            return null;
                        });
            }
        });
        connection = null;
    }

    private void onSplash(Minecraft client, FeedConnection source, String sender, String details) {
        if (source != connection || !config.BINGO_SPLASH_ALERTS || client.player == null) return;
        showAlert(client, sender, details);
    }

    public static void preview(Minecraft client) {
        showAlert(client, "Splash preview", "Hub 1");
    }

    public static boolean isSplashAnimation(ItemStack item) {
        return SPLASH_ID.equals(item.get(DataComponents.ITEM_MODEL));
    }

    private static void showAlert(Minecraft client, String sender, String details) {
        var hub = HUB_PATTERN.matcher(details);
        String title = "Bingo Splash";
        String subtitle = sender;
        if (hub.find()) {
            title = "Hub " + hub.group(1);
            subtitle = "Bingo Splash · " + sender;
        } else {
            String location = details.lines().filter(line -> !line.isBlank()).findFirst().orElse("");
            if (!location.isEmpty()) subtitle = location + " · " + sender;
        }
        int subtitleWidth = client.getWindow().getGuiScaledWidth() / 2 - 8;
        client.gui.hud.setTimes(5, 85, 10);
        client.gui.hud.setSubtitle(Component.literal(client.font.plainSubstrByWidth(subtitle, subtitleWidth)));
        client.gui.hud.setTitle(Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        MutableComponent message = Component.literal("[Bingo Splash] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(sender).withStyle(ChatFormatting.YELLOW));
        if (!details.isBlank()) {
            message.append(Component.literal(": " + details).withStyle(ChatFormatting.WHITE));
        }
        Utils.mutableComponentToChat(message);
        if (client.player != null) {
            ItemStack splashTotem = new ItemStack(Items.TOTEM_OF_UNDYING);
            splashTotem.set(DataComponents.ITEM_MODEL, SPLASH_ID);
            client.player.displayItemActivation(splashTotem);
        }
        client.getSoundManager().play(SimpleSoundInstance.forUI(SPLASH_SOUND, 1.0F, 1.0F));
    }

    private final class FeedConnection implements WebSocket.Listener {
        private final Minecraft client;
        private final StringBuilder text = new StringBuilder();
        private volatile long lastKeepaliveAt = System.nanoTime();
        private CompletableFuture<WebSocket> opening;

        private FeedConnection(Minecraft client) {
            this.client = client;
        }

        private void open() {
            opening = httpClient.newWebSocketBuilder()
                    .connectTimeout(CONNECT_TIMEOUT)
                    .buildAsync(FEED, this);
        }

        private boolean isClosed() {
            if (!opening.isDone()) return false;
            if (opening.isCompletedExceptionally()) return true;
            WebSocket socket = opening.join();
            return socket.isInputClosed() || socket.isOutputClosed();
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            if (data.length() > MAX_MESSAGE_LENGTH - text.length()) {
                socket.abort();
                return null;
            }

            text.append(data);
            if (last) {
                String message = text.toString();
                text.setLength(0);
                if ("KEEPALIVE".equals(message)) {
                    lastKeepaliveAt = System.nanoTime();
                    socket.request(1);
                    return null;
                }
                // The BSC feed sends sender|discordId|type|details, with the hub in details.
                String[] fields = message.split("\\|", 4);
                if (fields.length >= 3 && "SPLASH".equalsIgnoreCase(fields[2])) {
                    String details = fields.length == 4 ? fields[3] : "";
                    client.execute(() -> onSplash(client, this, fields[0], details));
                }
            }

            socket.request(1);
            return null;
        }
    }
}
