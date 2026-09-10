package dev.dglab.tactile.client;

import dev.dglab.tactile.feedback.FeedbackCoordinator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;

public final class DglabTactileClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(CommandManager.literal("dglab")
                    .then(CommandManager.literal("connect")
                            .executes(ctx -> {
                                FeedbackCoordinator.getInstance().ensureConnected();
                                return 1;
                            }))
                    .then(CommandManager.literal("status")
                            .executes(ctx -> {
                                FeedbackCoordinator.getInstance().printStatus();
                                return 1;
                            }))
            );
        });
    }
}