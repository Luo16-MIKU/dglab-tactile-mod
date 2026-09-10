package dev.dglab.tactile.feedback;

/** 一条物品触发的反馈描述：生成哪个指令、作用通道、数值参数、波形与展示名 */
public record TriggerDef(
        String id,
        String label,
        FeedbackKind kind,
        ChannelTarget channel,
        int value,
        int durationMs,
        Waveform waveform
) {
    public String describe() {
        String head = switch (kind) {
            case SET_INTENSITY -> "设绝对强度 " + value;
            case ADD_INTENSITY -> "递增强度 +" + value;
            case REDUCE_INTENSITY -> "递减强度 -" + value;
            case TEMP_INTENSITY -> "临时强度 " + value + " / " + durationMs + "ms";
            case RESET -> "清零/清理";
            case PULSE -> "波形·" + (waveform != null ? waveform.labelCn() : "?") + " / " + durationMs + "ms";
        };
        return label + " (" + channel + ") → " + head;
    }
}