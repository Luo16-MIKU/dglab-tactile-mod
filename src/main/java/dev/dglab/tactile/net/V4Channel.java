package dev.dglab.tactile.net;

/** V4 通道（与官方 dglab-kit V4Channel 一致：A=0, B=1） */
public enum V4Channel {
    A(0),
    B(1);

    public final int code;

    V4Channel(int code) {
        this.code = code;
    }
}