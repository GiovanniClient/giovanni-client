package rocket.giovanniclient.client.config;

import com.google.gson.annotations.Expose;
import com.mojang.blaze3d.Blaze3D;
import io.github.notenoughupdates.moulconfig.Config;
import io.github.notenoughupdates.moulconfig.annotations.Accordion;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorButton;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import rocket.giovanniclient.client.GiovanniClientClient;
import rocket.giovanniclient.client.util.Utils;

import java.net.URI;

@SuppressWarnings("unused")
public class AboutConfig extends Config {
    private long lastUpdateCheckClick = 0; // to cooldown update click checks

    @Expose
    @ConfigOption(name = "Check for Updates", desc = "Update check (§4CHECK ONLY!§r no auto update) on startup")
    @ConfigEditorBoolean
    public boolean AUTO_CHECK_FOR_UPDATES = true;

    @Expose
    @ConfigOption(name = "RatterScanner update check", desc = "Checking .jar safety via RatterScanner exposes your IP with them.")
    @ConfigEditorBoolean
    public boolean RATTER_SCANNER_CHECK = true;

    @ConfigOption(name = "Check for Updates", desc = "Manually check if an update is available.")
    @ConfigEditorButton(buttonText = "§lCheck!")
    public Runnable checkUpdateButton = () -> {
        final long currentTime = System.currentTimeMillis();
        final long CHECK_COOLDOWN_MILLIS = 5000;
        if (currentTime - lastUpdateCheckClick < CHECK_COOLDOWN_MILLIS) {
            long remainingSeconds = (CHECK_COOLDOWN_MILLIS - (currentTime - lastUpdateCheckClick)) / 1000 + 1;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIRE_EXTINGUISH, 1.0f));
            Utils.chat("Update check is on cooldown! Please wait " + remainingSeconds + " seconds.");
            return;
        }

        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        GiovanniClientClient.UPDATE_MANAGER.runUpdateFlow();

        lastUpdateCheckClick = currentTime; // Reset button cooldown
    };







    @Expose
    @Accordion
    @ConfigOption(name = "Credits", desc = "Used Software, Libraries and Code... and more...")
    public Credits us = new Credits();

    public static class Credits {
        @ConfigOption(name = "3D Rat Model (CC0 1.0)", desc = "sketchfab page is now down :(")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable bigratmonster = () -> Blaze3D.openUri(URI.create("https://3d.bigrat.monster/"));

        @ConfigOption(name = "Fritto Misto (Parody Cover)", desc = "SPLAAAAAAAAAAAAAAASH!")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable unprogrammadiantonioricci = () -> Blaze3D.openUri(URI.create("https://www.striscialanotizia.mediaset.it/cerca?search=fritto+misto"));

        @ConfigOption(name = "MoulConfig (LGPL 3.0)", desc = "")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable moulconfig = () -> Blaze3D.openUri(URI.create("https://github.com/NotEnoughUpdates/MoulConfig"));

        @ConfigOption(name = "Fabric (Apache 2.0)", desc = "")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable fabric = () -> Blaze3D.openUri(URI.create("https://github.com/FabricMC/fabric"));

        @ConfigOption(name = "Mixin (MIT)", desc = "")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable mixin = () -> Blaze3D.openUri(URI.create("https://github.com/SpongePowered/Mixin/"));

        @ConfigOption(name = "LibAutoUpdate (BSD-2-Clause)", desc = "")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable libautoupdate = () -> Blaze3D.openUri(URI.create("https://github.com/nea89o/libautoupdate"));

        @ConfigOption(name = "WI-Freecam (GPL 3.0)", desc = "")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable wi_freecam = () -> Blaze3D.openUri(URI.create("https://github.com/Wurst-Imperium/WI-Freecam"));

        @ConfigOption(name = "SkyHanni (LGPL 2.1)", desc = "used as inspiration for moulconfig implementation\n(moulconfig docs aren't the best)")
        @ConfigEditorButton(buttonText = "Source")
        public Runnable skyhanni = () -> Blaze3D.openUri(URI.create("https://github.com/hannibal002/SkyHanni/"));
    }

}
