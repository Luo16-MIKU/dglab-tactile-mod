package dev.dglab.tactile.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** 把状态输出到客户端聊天栏 */
public final class Chat {
    private Chat() {
    }

    public static void print(String msg) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.inGameHud != null && client.player != null) {
            client.inGameHud.getChatHud().addMessage(Text.literal(msg));
        }
    }
}