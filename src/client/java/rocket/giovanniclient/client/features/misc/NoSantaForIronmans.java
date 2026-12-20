package rocket.giovanniclient.client.features.misc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import rocket.giovanniclient.client.config.ConfigManager;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class NoSantaForIronmans {
    private static final Pattern GIFT_CONFIRMATION = Pattern.compile(
            "[A-Z]+! \\+[0-9][0-9,]* Coins gift with ([A-Za-z0-9_]{1,16})!");
    private static final Set<String> GIFTED_PLAYERS = ConcurrentHashMap.newKeySet();

    private NoSantaForIronmans() {}

    public static void onChatMessage(String plainText) {
        var confirmation = GIFT_CONFIRMATION.matcher(plainText.strip());
        if (confirmation.matches()) {
            GIFTED_PLAYERS.add(confirmation.group(1).toLowerCase(Locale.ROOT));
        }
    }

    public static boolean shouldHide(Player player) {
        var config = ConfigManager.getConfig();
        if (config == null || config.miscConfig == null || !config.miscConfig.NO_SANTA_FOR_IRONMANS) {
            return false;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null || player == localPlayer || !localPlayer.isHolding(
                stack -> !stack.isEmpty() && stack.getHoverName().getString().contains("Gift"))) {
            return false;
        }

        String nametag = player.getDisplayName().getString();
        return nametag.indexOf('♲') >= 0 || nametag.indexOf('Ⓑ') >= 0
                || GIFTED_PLAYERS.contains(player.getGameProfile().name().toLowerCase(Locale.ROOT));
    }
}
