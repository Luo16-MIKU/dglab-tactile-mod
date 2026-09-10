package dev.dglab.tactile.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * DG-LAB V4 控制端客户端。
 *
 * 协议链路：本模组(控制端) → 官方 V4 中继服务器 wss://trex.dungeon-lab.cn/v4
 *  → DG-LAB 4 APP(被控端扫码配对) → 蓝牙 → 郊狼设备。
 *
 * 关键帧与操作码均依据官方 dglab-kit 源码对齐：
 *   - hello 帧返回的 clientId 即 targetId，APP 用它接入；
 *   - 指令统一封装为 {type:message, clientId:<app>, data:{t:req, reqId, m:device.op, data:{...}}}；
 *   - device.op 动作类型：AppendPulseData=0, AddIntensity=3, SetTempIntensity=4, SetIntensity=7；
 *   - 通道：A=0, B=1。
 */
public class V4ControllerClient extends WebSocketClient {

    public enum State { IDLE, CONNECTING, WAITING_FOR_PEER, PAIRED }

    private final Consumer<String> logger;
    private final Consumer<String> pairingUrl;
    private final Consumer<String> onDevice;

    private final AtomicLong requestId = new AtomicLong(0);

    private volatile String targetId;
    private volatile String appClientId;
    private volatile String deviceSlotId;
    private volatile State state = State.IDLE;

    public V4ControllerClient(String url, Consumer<String> logger,
                              Consumer<String> pairingUrl, Consumer<String> onDevice)
            throws java.net.URISyntaxException {
        super(new URI(url));
        this.logger = logger != null ? logger : s -> {};
        this.pairingUrl = pairingUrl != null ? pairingUrl : s -> {};
        this.onDevice = onDevice != null ? onDevice : s -> {};
    }

    public String targetId() { return targetId; }
    public String deviceSlotId() { return deviceSlotId; }
    public State state() { return state; }

    /** 后台线程连接中继服务器（Java-WebSocket 自带异步线程） */
    public void connectAsync() {
        if (isOpen() || state == State.CONNECTING) {
            return;
        }
        state = State.CONNECTING;
        Thread t = new Thread(() -> {
            try {
                connectBlocking();
            } catch (Exception e) {
                logger.accept("[DG] 连接中继失败: " + e.getMessage());
                state = State.IDLE;
            }
        }, "dglab-controller");
        t.setDaemon(true);
        t.start();
    }

    // ---------- 对外指令 ----------

    public void setIntensity(V4Channel channel, int value) {
        operate(channel, OpCode.SET_INTENSITY, value, 0);
    }

    public void addIntensity(V4Channel channel, int delta) {
        operate(channel, OpCode.ADD_INTENSITY, delta, 0);
    }

    public void setTempIntensity(V4Channel channel, int value, int durationMs) {
        operate(channel, OpCode.SET_TEMP_INTENSITY, value, durationMs);
    }

    public void sendPulse(V4Channel channel, int durationMs, List<String> frames) {
        pulse(channel, durationMs, frames);
    }

    public void clearOperate(V4Channel channel) {
        if (appClientId == null || deviceSlotId == null) {
            return;
        }
        JsonObject op = new JsonObject();
        op.addProperty("s", deviceSlotId);
        op.addProperty("c", channel.code);
        sendAppMessage(method("device.op.clear", op));
    }

    public void clearAll() {
        if (appClientId == null) {
            return;
        }
        sendAppMessage(method("device.op.clear", null));
    }

    // ---------- 帧解析 ----------

    @Override
    public void onOpen(ServerHandshake handshake) {
        logger.accept("[DG] 已连接中继服务器");
    }

    @Override
    public void onMessage(String message) {
        JsonObject frame;
        try {
            frame = JsonParser.parseString(message).getAsJsonObject();
        } catch (Exception e) {
            return;
        }
        String type = frame.has("type") ? frame.get("type").getAsString() : "";
        switch (type) {
            case "hello" -> {
                targetId = frame.get("clientId").getAsString();
                state = State.WAITING_FOR_PEER;
                pairingUrl.accept("wss://trex.dungeon-lab.cn/v4/?tid=" + targetId);
            }
            case "client_attached" -> {
                appClientId = frame.get("clientId").getAsString();
                state = State.PAIRED;
                logger.accept("[DG] APP 已接入，正在获取设备…");
                requestDevices();
            }
            case "client_disconnected" -> {
                appClientId = null;
                state = State.WAITING_FOR_PEER;
                logger.accept("[DG] APP 已断开");
            }
            case "message" -> handleAppMessage(frame);
            default -> { }
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        state = State.IDLE;
        appClientId = null;
        logger.accept("[DG] 中继连接已关闭: " + reason);
    }

    @Override
    public void onError(Exception ex) {
        state = State.IDLE;
        logger.accept("[DG] 网络错误: " + ex.getMessage());
    }

    private void handleAppMessage(JsonObject frame) {
        JsonElement dataEl = frame.get("data");
        if (dataEl == null || !dataEl.isJsonObject()) {
            return;
        }
        JsonObject data = dataEl.getAsJsonObject();
        String ev = data.has("ev") ? data.get("ev").getAsString() : "";
        if (("devices.snapshot".equals(ev) || "devices.patch".equals(ev))) {
            JsonElement list = data.has("devices") ? data.get("devices")
                    : data.get("added");
            if (list != null && list.isJsonArray()) {
                for (JsonElement d : list.getAsJsonArray()) {
                    if (d.isJsonObject() && d.getAsJsonObject().has("slotId")) {
                        deviceSlotId = d.getAsJsonObject().get("slotId").getAsString();
                    }
                }
                if (deviceSlotId != null) {
                    onDevice.accept(deviceSlotId);
                }
            }
        }
    }

    private void requestDevices() {
        sendAppMessage(method("devices.get", null));
    }

    // ---------- 指令编码 ----------

    private void operate(V4Channel channel, int type, int value, int durationMs) {
        if (appClientId == null || deviceSlotId == null) {
            return;
        }
        JsonObject op = new JsonObject();
        op.addProperty("s", deviceSlotId);
        op.addProperty("c", channel.code);
        op.addProperty("t", type);
        op.addProperty("v", value);
        if (durationMs > 0) {
            op.addProperty("d", durationMs);
        }
        sendAppMessage(method("device.op", op));
    }

    private void pulse(V4Channel channel, int durationMs, List<String> frames) {
        if (appClientId == null || deviceSlotId == null || frames == null) {
            return;
        }
        JsonObject op = new JsonObject();
        op.addProperty("s", deviceSlotId);
        op.addProperty("c", channel.code);
        op.addProperty("t", OpCode.APPEND_PULSE_DATA);
        op.addProperty("d", durationMs);
        op.addProperty("ver", 3);
        JsonArray v = new JsonArray();
        for (String f : frames) {
            v.add(f);
        }
        op.add("v", v);
        sendAppMessage(method("device.op", op));
    }

    private JsonObject method(String m, JsonObject op) {
        JsonObject data = new JsonObject();
        data.addProperty("t", "req");
        data.addProperty("reqId", Long.toString(requestId.incrementAndGet()));
        data.addProperty("m", m);
        if (op != null) {
            data.add("data", op);
        }
        return data;
    }

    private void sendAppMessage(JsonObject data) {
        if (appClientId == null) {
            return;
        }
        JsonObject root = new JsonObject();
        root.addProperty("type", "message");
        root.addProperty("clientId", appClientId);
        root.add("data", data);
        send(root.toString());
    }

    private static final class OpCode {
        static final int APPEND_PULSE_DATA = 0;
        static final int ADD_INTENSITY = 3;
        static final int SET_TEMP_INTENSITY = 4;
        static final int SET_INTENSITY = 7;
    }
}