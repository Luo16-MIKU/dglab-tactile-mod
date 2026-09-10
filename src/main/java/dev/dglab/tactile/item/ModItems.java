package dev.dglab.tactile.item;

import dev.dglab.tactile.config.ModConfig;
import dev.dglab.tactile.feedback.ChannelTarget;
import dev.dglab.tactile.feedback.FeedbackKind;
import dev.dglab.tactile.feedback.TriggerDef;
import dev.dglab.tactile.feedback.Waveform;
import dev.dglab.tactile.feedback.WaveformRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** 注册一批测试物品：右键触发「强度的全覆盖操作」或「波形下发」 */
public final class ModItems {

    public static final String MOD_ID = "dglab_tactile";

    private ModItems() {
    }

    public static void registerAll(ModConfig config, WaveformRegistry waves) {
        List<TriggerDef> defs = new ArrayList<>();

        // —— 强度全覆盖：绝对 / 递增 / 递减 / 临时 / 清零 ——
        defs.add(def("strength_set", "强度·设绝对", FeedbackKind.SET_INTENSITY,
                ChannelTarget.BOTH, config.intensityValue, 0, null));
        defs.add(def("strength_add", "强度·递增", FeedbackKind.ADD_INTENSITY,
                ChannelTarget.BOTH, config.addDelta, 0, null));
        defs.add(def("strength_reduce", "强度·递减", FeedbackKind.REDUCE_INTENSITY,
                ChannelTarget.BOTH, config.addDelta, 0, null));
        defs.add(def("strength_temp", "强度·临时", FeedbackKind.TEMP_INTENSITY,
                ChannelTarget.BOTH, config.tempValue, config.tempDurationMs, null));
        defs.add(def("strength_reset", "强度·清零", FeedbackKind.RESET,
                ChannelTarget.BOTH, 0, 0, null));

        // —— 波形覆盖：DG-LAB 官方 24 种内置波形帧数据（ver=3, A/B 全通道）——
        String[][] waves24 = {
                {"extrustion", "挤压"}, {"bubble", "气泡"}, {"rhythm", "律动"},
                {"air_waves", "电波"}, {"dance", "舞步"}, {"climb", "攀登"},
                {"shade", "阴影"}, {"pulse", "脉冲"}, {"breathing", "呼吸"},
                {"tide", "潮汐"}, {"pulsating", "脉动"}, {"quick_rub", "快揉"},
                {"gradualrub", "揉搓"}, {"heartbeat", "心跳"}, {"compress", "压迫"},
                {"rhythmic", "节奏"}, {"grainy", "麻点"}, {"bouncy", "弹跳"},
                {"ripple", "涟漪"}, {"rainfall", "细雨"}, {"tempo_tap", "节拍"},
                {"signal", "信号"}, {"tease_1", "撩动"}, {"tease_2", "戏弄"},
        };
        for (String[] w : waves24) {
            defs.add(def("wave_" + w[0], "波形·" + w[1], FeedbackKind.PULSE,
                    ChannelTarget.BOTH, 0, config.pulseDurationMs, waves.get(w[0])));
        }

        // —— 波形强度·轻/中/强 三种固定等级单通道触发 ——
        defs.add(def("wave_light", "波形·轻度", FeedbackKind.PULSE,
                ChannelTarget.BOTH, 0, config.pulseDurationMs, waves.get("pulse")));
        defs.add(def("wave_medium", "波形·中度", FeedbackKind.PULSE,
                ChannelTarget.BOTH, 0, config.pulseDurationMs, waves.get("rhythm")));
        defs.add(def("wave_strong", "波形·强力", FeedbackKind.PULSE,
                ChannelTarget.BOTH, 0, config.pulseDurationMs, waves.get("compress")));

        // —— 通道专项：仅 A 通道 / 仅 B 通道 ——
        defs.add(def("strength_set_a", "强度·A通道·设绝对", FeedbackKind.SET_INTENSITY,
                ChannelTarget.A, config.intensityValue, 0, null));
        defs.add(def("strength_set_b", "强度·B通道·设绝对", FeedbackKind.SET_INTENSITY,
                ChannelTarget.B, config.intensityValue, 0, null));
        defs.add(def("wave_pulse_a", "波形·A通道·脉冲", FeedbackKind.PULSE,
                ChannelTarget.A, 0, config.pulseDurationMs, waves.get("pulse")));
        defs.add(def("wave_pulse_b", "波形·B通道·脉冲", FeedbackKind.PULSE,
                ChannelTarget.B, 0, config.pulseDurationMs, waves.get("pulse")));

        List<ItemStack> placeholder = new ArrayList<>();
        for (TriggerDef d : defs) {
            FeedbackTriggerItem item = new FeedbackTriggerItem(new Item.Settings(), d);
            Registry.register(Registries.ITEM, Identifier.of(MOD_ID, d.id()), item);
            placeholder.add(new ItemStack(item));
        }

        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> placeholder.get(0))
                .displayName(Text.literal("DgLab Tactile"))
                .entries((ctx, entries) -> placeholder.forEach(entries::add))
                .build();
        Registry.register(Registries.ITEM_GROUP, Identifier.of(MOD_ID, "main"), group);
    }

    private static TriggerDef def(String id, String label, FeedbackKind kind,
                                  ChannelTarget channel, int value, int durationMs, Waveform wave) {
        return new TriggerDef(id, label, kind, channel, value, durationMs, wave);
    }
}