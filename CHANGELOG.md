# 变更日志

## v1.5.1 — 2026-12-27

**时刻钟（新饰品）**

- 独立 Curios 饰品，独占「钟」槽。tooltip 自绘裂纹钟面：读世界时间走的三根针、12 个小时符文、60 个分钟符文。
- 时针刻 24 条大削弱、分针刻 60 条小削弱；第 x 枚符文从 x−0.5 到 x+0.5 生效，跨过 12 点逐枚替换。
- Shift 看时符、Alt 看分符。**诅咒效果尚未接入**（当前只显示）。

**非洲立方（新饰品）**

- 独立 Curios 饰品，独占「厄运」槽。
- 32.5% 战利品整批落空 / 79.9% 受伤倍率（0 级 ×0.5，其余 ×经验等级）/ 时运、抢夺 −3。
- 66.6% 暴击变普通 / 49.9% 低耐久损耗翻倍 / 38.8% 钓鱼脱钩 / 16.6% 临门一脚留 1 血。
- 49.9% 普通箭不可回收 / 32.5% 经验落空 / 16.6% 药水时长缩到 10% / 29.9% 食物不提供营养。

## v1.5.0 — 2026-10-29

**七福（新）**

- 戴上戒指后，七咒之外再叠加七条祝福，强度按硬件**反向**缩放：
  熄（堆内存）/ 缓（显卡）/ 稳（CPU 核心）/ 远（视距）/ 净（实测帧率）/ 明（分辨率）/ 谦（等级）。
- 属性走服务端 `AttributeModifier`（transient，不写 NBT），每 20 tick 按「心跳」刷新；
  摘戒指 3 秒后自动撤销。
- `净` 的判据是**实测帧率**（进世界头两秒、七咒压帧率之前测的），超过 120fps 开始倒扣护甲。
- 全套参数进配置 `[boon]`，含 `overrideHeapMb / overrideCores / overrideGpuTier / overrideFps` 便于强机调试。

**tooltip 重做（自绘）**

- 原版 tooltip 是文本列表，无法做动效 → 改为 `RenderTooltipEvent.Pre` 取消 + 自绘面板。
- 14 个单字（红=七咒、蓝=七福）分两层：内层整体向外胀，外层整体向内收，
  两组角度固定错开 25.71°，在半径相交那一刻从对方空位穿过。
- `Shift` 看七咒详情、`Alt` 看七福详情。
- 面板 z 序抬到 400（否则被物品图标 z=150 盖住），加渐变、外发光、四角装饰。

**新增 `/curse diag`**

- 一次看清：`tickServer` 心跳、实测 mspt、淤积占用、七福实时数值、硬件判定。

**修复**

- 环上诅咒名两个字、祝福一个字 → 统一取首字。
- `GlitchRuntime.seed` 从未赋值（贴图遗失每轮坏同一批）。
- 「缓」与「停钟」抢 `framerateLimit`：停钟播放期间让路。


## v1.4.0 — 2026-10-28

**文案**

- tooltip 重写：先说物（"它凉得像一枚刚从深水里捞出来的戒指"），再刻字，最后规矩一句。
- 七咒改名：停钟 / 淤积 / 垂烬 / 乱指 / 沉夜 / 失手 / 迟世，各配一句铭文。
- **每咒两行**：上面铭文、下面真实作用（新增 `curse.sevencurses.<id>.effect` 键）。
- 16 个渲染故障一并雅化（贴图遗失 / 经纬错织 / 显存碎屑 / … / 假死）。
- HUD 改为 `受咒：%s` / `异象：%s`，`/curse list` 也带作用串。

**迟世（TPS）**

- `MinecraftServer.tickServer` Mixin 每 tick 无条件 `tickSeen++`：**Mixin 存活变成可观测事实**。
- RETURN 处记 `nanoTime` 实测 tick 周期（EMA，丢弃 >2s 的暂停/加载样本）。
- `TpsSpikeGlitch.onTick()` 观察 10 tick：心跳不动 → WARN + 自动切 `ServerTickEvent` 兜底；
  心跳恢复则关掉兜底（避免两边同时睡）。
- 睡眠区间进配置：`heavy.tps_spike.minSleepMs/maxSleepMs`（默认 60/200）。
- 正在放「迟世」时 F3 显示**实测** mspt/TPS，并标 `[七咒 · 迟世 / 实测]`。

**淤积（内存）**

- 旧版只占 20% 堆且看门狗在堆较满时**一个字节都不分配**（静默失效），重写。
- 双层：占位 `maxHeap × holdFraction`（默认 0.25，夹 256MB~3GB，硬保证留 25% 空）
  + 搅动线程 `sevencurses-memchurn`（4MB 轮转、保留 12 个 ≈48MB 活动集）。
- `hardStop()` 统一清理（池 + 线程 + flag），`GlitchRuntime.resetAll()` 改调它。
- F3 多一行 `淤积: held / target / churn`。

**新增**

- `/curse diag` 诊断面板：Mixin 存活、睡掉多少 tick/ms、实测 mspt、淤积占用、配置口径。
- `RenderGlitch.onTick()` 默认方法（播放期间的每 tick 回调）。

**修复**

- `GlitchRuntime.seed` 从未赋值 → 「贴图遗失」每轮坏的都是同一批贴图。
- `ClientBootstrap` 重复 import。

---

## v1.3.0 — 2026-10-03

- 七咒全部落地（停钟 / 内存 / 显卡 / 键盘 / 亮度 / 鼠标 / TPS）。
- 15→16 个渲染故障；调度器加权随机、冷却、强度过滤、单次上限。
- `DebugScreenOverlayMixin` 塞假 GPU / mspt / TPS 行。

## v1.1.x — 2026-10-02

- TPS 咒改走 `MinecraftServer.tickServer` Mixin（`ServerTickEvent` 不可靠）。
- 锁内存改成"安全版"（有界池 + 看门狗，不真 OOM）。

## v1.0.0 — 2026-10-01

- 戒指本体（Curios 饰品，创造模式才可取下）+ 七咒框架。

## v0.2.0 — 2026-09-30

- 第 3 咒「显卡临终」完整版（LIGHT / MEDIUM / HEAVY 全组）。
- 第 4 咒「键盘错位」：SWAP / ROTATE / DEAD 三种模式。

## v0.1.0 — 2026-09-30

- 项目起步：贴图丢失 / UV 拉花 / 假花屏。
