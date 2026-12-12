package dev.worldliner.client.command;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import dev.worldliner.client.navigation.NavigationController;
import net.minecraft.text.Text;

/** Chat commands provide touch-friendly controls on mobile launchers. */
public final class WorldLinerCommands {
    private WorldLinerCommands() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("worldliner")
                        .then(ClientCommandManager.literal("cancel")
                                .executes(context -> {
                                    if (NavigationController.getTarget() == null) {
                                        context.getSource().sendFeedback(Text.literal("§bWorld Liner §7» §cNo active route."));
                                        return 0;
                                    }
                                    NavigationController.clear();
                                    return Command.SINGLE_SUCCESS;
                                }))));
    }
}
