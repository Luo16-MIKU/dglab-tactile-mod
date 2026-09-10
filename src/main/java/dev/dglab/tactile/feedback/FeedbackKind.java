package dev.dglab.tactile.feedback;

/** 物品触发的高层反馈类型，映射到 V4 device.op / device.op.clear 指令 */
public enum FeedbackKind {
    /** 绝对强度：SetIntensity (t=7) */
    SET_INTENSITY,
    /** 相对递增：AddIntensity (t=3, 正值) */
    ADD_INTENSITY,
    /** 相对递减：AddIntensity (t=3, 负值) */
    REDUCE_INTENSITY,
    /** 临时强度：SetTempIntensity (t=4, 带时长) */
    TEMP_INTENSITY,
    /** 清零/清理全部任务：device.op.clear */
    RESET,
    /** 下发波形：AppendPulseData (t=0) */
    PULSE
}