# Dg-Lab Tactile（Fabric 1.21.1 测试模组）

一个**最小可编译**的 Minecraft 客户端模组：手持测试物品右键，即可触发 DG-LAB 郊狼设备的
「强度全覆盖操作」或「波形下发」，基于官方最新 **V4 Socket 协议**实现。

> 阶段交付：先只做「几个物品触发强度/波形」，模组其它能力（伤害映射、HUD、载具联动等）后续确认后再扩展。

## 技术栈

| 项 | 值 |
|---|---|
| 游戏 | Minecraft 1.21.1 |
| 加载器 | Fabric（Loom 1.7-SNAPSHOT） |
| Java | 21 |
| 协议 | DG-LAB V4（与官方 dglab-kit 源码对齐） |
| WebSocket | Java-WebSocket 1.5.6（随模组打包） |

## 链路

```
游戏内右键物品 → FeedbackCoordinator → V4ControllerClient
   → wss://trex.dungeon-lab.cn/v4（官方中继）
   → DG-LAB 4 APP（扫码配对 targetId）
   → 蓝牙 → 郊狼设备输出强度/波形
```

## 构建

方式一（IDE）：用 IntelliJ IDEA 打开本目录，生成 `gradle wrapper`，再运行 `./gradlew build`，
产物在 `build/libs/dglab-tactile-0.1.0.jar`。装进 `.minecraft/mods/`。

方式二（命令行）：

```bash
gradle wrapper
./gradlew build
```

首次构建会从网络下载 Minecraft / 中间映射 / Fabric 工具链，耗时较长。

## 使用步骤

1. 启动游戏，进任意世界。按 `/` 打开命令，先连接并拿到配对链接：
   `/dglab connect`（会打印配对 URL）或 `/dglab status` 查看状态。
2. 在创造模式搜索「DgLab Tactile」物品栏，拿到测试物品。
3. 用手机 DG-LAB 4 APP 「Socket 控制」页，扫描/输入配对链接 `wss://trex.dungeon-lab.cn/v4/?tid=<targetId>`。
4. 手持物品右键，观察聊天栏提示与设备输出。

### 物品清单（右键触发）

| 注册名 | 说明 | 覆盖能力 |
|---|---|---|
| `strength_set` | 强度·设绝对(AB) | SetIntensity (t=7) |
| `strength_add` | 强度·递增(AB) | AddIntensity (t=3) |
| `strength_reduce` | 强度·递减(AB) | AddIntensity 负值 |
| `strength_temp` | 强度·临时(AB) | SetTempIntensity (t=4, 带时长) |
| `strength_reset` | 强度·清零(AB) | device.op.clear |
| `wave_pulse/heartbeat/rhythm/tide/breathing/climb` | 波形下发(AB) | AppendPulseData (t=0, ver=3) |

## 配置（`config/dglab_tactile.json`）

- `relayUrl`：中继服务器地址（默认官方）。
- `maxIntensity`：模组侧强度上限，所有绝对/临时强度会被钳制到该值以内。
- `intensityValue` / `addDelta` / `tempValue` / `tempDurationMs` / `pulseDurationMs`：各物品默认参数。

## 关键实现位置

- `net/V4ControllerClient` — V4 控制端接线、帧编解码、`device.op` 生成（操作码见 `OpCode`）。
- `feedback/FeedbackCoordinator` — 把物品触发翻译成指令、按上限钳制。
- `feedback/WaveformRegistry` — 读取 `assets/dglab_tactile/waveforms/coyote.json`（官方真实帧数据）。
- `item/ModItems` — 物品与创造模式物品栏注册。

## 待确认/后续

- 伤害/状态/载具事件映射引擎
- HUD 强度/波形可视化与 YACL 图形配置
- 内嵌 WebSocket 中继（当前为官方中继 + 客户端直连，更贴近 Blank DG-LAB 的「零外部后端」待后续做）
- 多版兼容（NeoForge / 1.21.11 / 26.x）

## 许可

基于官方 GPL-3.0 协议与 Blank DG-LAB（LGPL-3.0）思路二次开发。本模组以 LGPL-3.0 发布；
协议层不得用于商业用途，请遵守官方开源声明。