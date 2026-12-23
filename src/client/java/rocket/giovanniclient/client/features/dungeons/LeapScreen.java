package rocket.giovanniclient.client.features.dungeons;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import rocket.giovanniclient.client.features.dungeons.DungeonConfig.SpiritLeapOptions;
import rocket.giovanniclient.client.features.dungeons.LeapTargets.LeapTarget;
import rocket.giovanniclient.client.util.InventoryUtils;

import java.util.List;

final class LeapScreen extends ContainerScreen {
    private final LeapMenu leapMenu;

    LeapScreen(ContainerScreen original, Inventory inventory, SpiritLeapOptions options) {
        super(original.getMenu(), inventory, original.getTitle());
        leapMenu = new LeapMenu(options, font, this::select);
    }

    @Override
    protected void init() {
        super.init();
        leapMenu.init(minecraft, width, height, this::addWidget);
        containerTick();
    }

    @Override
    protected void containerTick() {
        LocalPlayer player = minecraft.player;
        leapMenu.setTargets(player == null ? List.of() : LeapTargets.read(getMenu(), player));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Keep the dungeon visible behind the leap buttons.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        leapMenu.extractRenderState(graphics, getTitle(), width, mouseX, mouseY, partialTick);
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return false;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ContainerInput input) {
        // Only the visible leap buttons may interact with the server menu.
    }

    private void select(LeapTarget selected) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.screen() != this || !getMenu().getCarried().isEmpty()) return;

        for (LeapTarget live : LeapTargets.read(getMenu(), player)) {
            if (live.slot() == selected.slot() && !live.dead() && live.name().equalsIgnoreCase(selected.name())) {
                InventoryUtils.clickSlot(minecraft, getMenu(), live.slot(), InventoryUtils.MouseButton.LEFT,
                        ContainerInput.PICKUP);
                return;
            }
        }
    }

    static Screen preview(SpiritLeapOptions options) {
        return new Screen(Component.literal("Spirit Leap Preview")) {
            private final LeapMenu leapMenu = new LeapMenu(options, font, target -> onClose());

            @Override
            protected void init() {
                leapMenu.init(minecraft, width, height, this::addWidget);
                leapMenu.setTargets(List.of(
                        new LeapTarget(-1, "MockMage", DungeonClass.MAGE, false, ItemStack.EMPTY),
                        new LeapTarget(-1, "MockArcher", DungeonClass.ARCHER, false, ItemStack.EMPTY),
                        new LeapTarget(-1, "MockTank", DungeonClass.TANK, false, ItemStack.EMPTY),
                        new LeapTarget(-1, "MockHealer", null, true, ItemStack.EMPTY)
                ));
            }

            @Override
            public boolean isPauseScreen() {
                return false;
            }

            @Override
            public boolean isInGameUi() {
                return true;
            }

            @Override
            public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
                // Match the in-dungeon menu's transparent background.
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
                leapMenu.extractRenderState(graphics, getTitle(), width, mouseX, mouseY, partialTick);
            }
        };
    }
}
