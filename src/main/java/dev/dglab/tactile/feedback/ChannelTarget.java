package dev.dglab.tactile.feedback;

import dev.dglab.tactile.net.V4Channel;

import java.util.List;

/** 指令作用到的通道：单 A、单 B、或 A/B 全包 */
public enum ChannelTarget {
    A,
    B,
    BOTH;

    public List<V4Channel> channels() {
        if (this == BOTH) {
            return List.of(V4Channel.A, V4Channel.B);
        }
        return List.of(this == A ? V4Channel.A : V4Channel.B);
    }

    @Override
    public String toString() {
        return this == BOTH ? "AB" : name();
    }
}