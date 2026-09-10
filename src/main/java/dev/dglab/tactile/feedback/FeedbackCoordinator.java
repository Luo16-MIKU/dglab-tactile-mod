package dev.dglab.tactile.feedback;

import dev.dglab.tactile.config.ModConfig;
import dev.dglab.tactile.net.V4Channel;
import dev.dglab.tactile.net.V4ControllerClient;
import dev.dglab.tactile.ui.Chat;

/**
 * 反馈协调器：把物品触发的 TriggerDef 翻译成 V4 指令下发。
 * 连接中继首次触发时懒建立，强度按配置上限钳制。
 */
public final class FeedbackCoordinator {

    private static final FeedbackCoordinator INSTANCE = new FeedbackCoordinator();

    public static FeedbackCoordinator getInstance() {
        return INSTANCE;
    }

    private ModConfig config;
    private V4ControllerClient client;

    private FeedbackCoordinator() {
    }

    public void init(ModConfig config) {
        this.config = config;
    }

    public void ensureConnected() {
        if (client == null) {
            try {
                client = new V4ControllerClient(
                        config.relayUrl,
                        Chat::print,
                        url -> {
                            Chat.print("配对链接: " + url);
                            Chat.print("用 DG-LAB 4 APP 扫描二维码或直接输入该地址");
                        },
                        slot -> Chat.print("已挂载设备 slotId=" + slot));
            } catch (Exception e) {
                Chat.print("创建控制器失败: " + e.getMessage());
                return;
            }
        }
        client.connectAsync();
    }

    public void trigger(TriggerDef def) {
        ensureConnected();
        if (client == null) {
            return;
        }
        V4ControllerClient.State state = client.state();
        if (state == V4ControllerClient.State.IDLE || state == V4ControllerClient.State.CONNECTING) {
            Chat.print("正在连接中继…请稍后再按");
            return;
        }
        if (state == V4ControllerClient.State.WAITING_FOR_PEER) {
            Chat.print("尚未配对：请用 DG-LAB 4 APP 扫描上方配对链接");
            return;
        }
        if (client.deviceSlotId() == null) {
            Chat.print("尚未拿到设备 slotId，请确认 APP 已暴露设备");
            return;
        }

        int value = Math.min(def.value(), config.maxIntensity);
        for (V4Channel ch : def.channel().channels()) {
            switch (def.kind()) {
                case SET_INTENSITY -> client.setIntensity(ch, value);
                case ADD_INTENSITY -> client.addIntensity(ch, def.value());
                case REDUCE_INTENSITY -> client.addIntensity(ch, -def.value());
                case TEMP_INTENSITY -> client.setTempIntensity(ch, value, def.durationMs());
                case RESET -> client.clearOperate(ch);
                case PULSE -> client.sendPulse(ch, def.durationMs(), def.waveform().frames());
            }
        }
        Chat.print("已触发: " + def.describe());
    }

    public void printStatus() {
        ensureConnected();
        if (client == null) {
            Chat.print("[DG] 状态: IDLE");
            return;
        }
        Chat.print("[DG] 状态: " + client.state()
                + "  targetId=" + client.targetId()
                + "  slotId=" + client.deviceSlotId());
    }
}