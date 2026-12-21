package rocket.giovanniclient.client.features.rift;
// Dreadfarm, Around Colosseum, West Village, Colosseum, Village Plaza, Infested House

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;

public class RiftConfig {
    @Expose
    @ConfigOption(name = "Auto Agaricus Cap", desc = "Look at the mushrooms")
    @ConfigEditorBoolean
    public boolean AUTOAGARICUS_CAP_TOGGLE = false;

    @Expose
    @ConfigOption(name = "Bacte Death Alert", desc = "Show a local chat message when you enter the Rift and Bacte's row is all slime blocks.")
    @ConfigEditorBoolean
    public boolean BACTE_DEATH_ALERT = true;
}
