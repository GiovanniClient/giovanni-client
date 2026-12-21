package rocket.giovanniclient.client.features.rift;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.AbstractFeature;
import rocket.giovanniclient.client.util.PlayerLocator;
import rocket.giovanniclient.client.util.Utils;

public final class BacteDeathAlert extends AbstractFeature {
    private static final BlockPos ROW_START = new BlockPos(-130, 67, -73);
    private static final BlockPos ROW_END = new BlockPos(-141, 67, -73);

    private ClientLevel level;
    private boolean checkedThisVisit;

    @Override
    public void onTick(Minecraft client) {
        if (level != client.level) {
            level = client.level;
            checkedThisVisit = false;
        }
        if (level == null || client.player == null) return;

        String area = PlayerLocator.getPlayerArea();
        if ("None".equals(area)) return;
        if (!"The Rift".equals(area)) {
            checkedThisVisit = false;
            return;
        }
        if (checkedThisVisit || !ConfigManager.getConfig().riftconfig.BACTE_DEATH_ALERT) return;

        // The entire row is in the same chunk.
        if (!level.isLoaded(ROW_START)) return;
        checkedThisVisit = true;

        for (BlockPos pos : BlockPos.betweenClosed(ROW_START, ROW_END)) {
            if (!level.getBlockState(pos).is(Blocks.SLIME_BLOCK)) return;
        }
        Utils.chat("Bacte has just died.");
    }

    @Override
    public void onWorldUnload(Minecraft client) {
        level = null;
        checkedThisVisit = false;
    }
}
