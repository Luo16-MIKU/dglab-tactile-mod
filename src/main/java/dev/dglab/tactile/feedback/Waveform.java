package dev.dglab.tactile.feedback;

import java.util.List;

/** 一条波形：id 供引用，frames 为 V4 波形数据帧（十六进制，ver=3） */
public record Waveform(String id, String labelCn, String labelEn, List<String> frames) {

    public boolean isValid() {
        return frames != null && !frames.isEmpty();
    }
}