package dev.worldliner.client.command;

import com.mojang.brigadier.Command;
import dev.worldliner.client.navigation.AutoExploreController;
import dev.worldliner.client.navigation.NavigationController;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;

/** Chat commands provide touch-friendly controls on mobile launchers. */
public final class WorldLinerCommands {
    private WorldLinerCommands() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("worldliner")
                        .then(ClientCommandManager.literal("cancel")
                                .executes(context -> {
                                    if (AutoExploreController.isActive()) {
                                        AutoExploreController.stop(net.minecraft.client.MinecraftClient.getInstance());
                                    }
                                    if (NavigationController.getTarget() == null) {
                                        context.getSource().sendFeedback(Text.literal("§bWorld Liner §7» §cNo active route."));
                                        return 0;
                                    }
                                    NavigationController.clear();
                                    return Command.SINGLE_SUCCESS;
                                }))
                        .then(ClientCommandManager.literal("auto")
                                .then(ClientCommandManager.literal("start")
                                        .executes(context -> {
                                            AutoExploreController.start(net.minecraft.client.MinecraftClient.getInstance());
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(ClientCommandManager.literal("stop")
                                        .executes(context -> {
                                            AutoExploreController.stop(net.minecraft.client.MinecraftClient.getInstance());
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(ClientCommandManager.literal("skip")
                                        .executes(context -> {
                                            AutoExploreController.skip(net.minecraft.client.MinecraftClient.getInstance());
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(ClientCommandManager.literal("status")
                                        .executes(context -> {
                                            String status = AutoExploreController.isActive() ? "§aRUNNING" : "§cSTOPPED";
                                            context.getSource().sendFeedback(Text.literal("§bWorld Liner §7» Auto Explore: " + status));
                                            return Command.SINGLE_SUCCESS;
                                        })))));
    }
}
