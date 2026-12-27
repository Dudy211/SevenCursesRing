# 七咒之戒 · SevenCursesRing

> 它凉得像一枚刚从深水里捞出来的戒指。
> 戴上它的人会听见——很远的深处，有玻璃在慢慢裂开。

## ⚠️ 前置需求（装之前先看这个）

| 需要 | 版本 | 不满足会怎样 |
|---|---|---|
| **Minecraft** | **1.20.1**（`[1.20.1, 1.20.2)`） | 1.20.2 / 1.21 装不上，游戏直接拒载 |
| **Forge** | **47.x**（`[47,)`） | Fabric / NeoForge / Quilt 都不行 |
| **Curios API** | **5.14.1 或更高** | 必需。戒指 / 时刻钟 / 非洲立方都是 Curios 饰品，没装会报「缺少依赖 curios」 |
| **端** | **纯客户端** | 服务器**不用装**（`displayTest=IGNORE_ALL_VERSION`），装别人服也能用 |

- 下载：把 `sevencurses-forge-1.20.1-x.y.z.jar` 丢进 `.minecraft/mods/`
- **不需要**：OptiFine、Sodium/Embeddium、光影、任何前置库
- 客户端配置在 `config/sevencurses-client-v2.toml`（文件名带 v2，防止旧默认值覆盖）

戒指一旦戴上，七咒同时上身；`/curse toggle` 关不掉，**只有创造模式的手摘得下它**。

---

## 七咒

| # | 名 | 铭文 | 真实作用 |
|---|---|---|---|
| 1 | 停钟 | 钟摆停在格与格之间 | 帧率锁到 5~15，画面像幻灯片 |
| 2 | 淤积 | 有什么在胸腔里越堆越多 | 占 25% 堆 + 持续搅动，一阵一阵地顿（GC） |
| 3 | 垂烬 | 火将熄时，画面先乱 | 16 种渲染故障随机上演：贴图、花屏、黑幕、假死机 |
| 4 | 乱指 | 手还记得路，路已被挪走 | 全键打乱，只豁免 ESC；错一阵、好一阵 |
| 5 | 沉夜 | 白天也这样黑 | gamma 压到 0 + 黑雾，世界几乎全黑 |
| 6 | 失手 | 你指东，它偏往西 | 鼠标忽然不动，或者整个反向 |
| 7 | 迟世 | 世界开始慢半拍回应你 | 服务端每 tick 睡 60~200ms，TPS 掉到 4~8 |

「垂烬」底下的 16 种故障（`/curse glitch list` 可看）：

`贴图遗失` `经纬错织` `显存碎屑` `深浅失序` `颜色叛变` `断信` `呼吸不匀` `褪色`
`停钟` `沉夜` `失手` `空间拉伤` `目眩` `假死` `迟世` `淤积`

调度规则：同时只放一个故障；每次 2~6 秒（个别 ×2）；同一种故障冷却 3 秒；
默认只放强度上限以下的（`maxIntensity=2` = 全开）。

---

## 七福（戴着戒指时同时生效）

规则一条：**机器越好，福越弱；机器越烂，福越强。**

| 名 | 依据 | 实际数值 |
|---|---|---|
| 熄 | Java 堆上限 | 2G→30★、4G→20★、8G→10★ |
| 缓 | 显卡档位 | 核显 240fps / 中端 59 / 顶级 **10** |
| 稳 | CPU 核心数 | 2核×3.03、8核×1.00、16核×0.57（24核以上触底 0.5） |
| 远 | 视距（实时） | 4格×1.47、12格×1.22、32格×0.90 |
| 净 | 实测帧率（实时） | 60帧 +7.5 甲、120帧 0、144帧 **−3**（可倒扣） |
| 明 | 分辨率（实时） | 1080p×1.0、4K×0.4（下限 1280×720，防止缩窗口刷分） |
| 谦 | 玩家等级 | 每级 −3%，30 级后七福归零（可配置） |

> 属性类（生命/伤害/护甲/移速/经验）是**服务端权威**的：单机或自己开的服有效，
> 进别人的服务器会被对方服务端顶回去。视觉/输入类七咒不受影响。

---

## 其他饰品

**时刻钟**（独立 Curios 饰品，独占「钟」槽）

- 悬浮时自绘裂纹钟面，指针跟着游戏时间走。
- 时针刻 24 条大削弱、分针刻 60 条小削弱；第 x 枚符文只在 x−0.5 ~ x+0.5 生效，跨过 12 点逐枚替换。
- Shift 看时符、Alt 看分符。24 条时符与 60 条分符**全部实装**（属性每 tick 重算，摘下自动消失）。

**非洲立方**（独立 Curios 饰品，独占「厄运」槽）

> 它有六个面，每一面都朝下。

| 效果 | 概率 |
|---|---:|
| 战利品整批落空 | 32.5% |
| 受伤倍率（0 级 ×0.5，其余 ×经验等级） | 79.9% |
| 时运 / 抢夺 有效等级 −3 | 恒定 |
| 暴击变普通攻击 | 66.6% |
| 低耐久损耗翻倍 | 49.9% |
| 钓鱼脱钩 | 38.8% |
| 临门一脚留 1 血 | 16.6% |
| 普通箭不可回收 | 49.9% |
| 经验获取落空 | 32.5% |
| 药水效果时长缩到 10% | 16.6% |
| 食物不提供营养/饱和度 | 29.9% |

---

## 安装

1. Minecraft **1.20.1** + **Forge 47.x**
2. 装 [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios)（5.14.1+）
3. 把 `sevencurses-forge-1.20.1-*.jar` 丢进 `mods/`

创造模式物品栏里有「七咒之戒」，也可以：

```
/give @p sevencurses:seven_curses_ring
```

戴上后右侧 HUD 会显示 `受咒：…` 与当前 `异象：…`。第一次进世界也会自动发一枚（每个存档只发一次）。

---

## 指令

```
/curse list                              七咒状态（带真实作用）
/curse toggle <id>                       开/关某一咒（戒指戴着时无效）
/curse glitch list                       列出 16 种渲染故障
/curse glitch now <id>                   立刻放一个（跳过随机与强度过滤）
/curse glitch stop                       停止当前故障并复原
/curse diag                              诊断：Mixin 存活 / 实测 mspt / 淤积占用
/curse panic                             一键平息全部
```

`DELETE` 键 = 紧急解除（等同 `/curse panic`）。

### `/curse diag` 怎么读

```
迟世：在放  睡掉 37 tick / 5210ms  兜底=关
tickServer 调用 1832 次（Mixin 存活）
实测 mspt 132.4  推得 TPS 7.6
淤积：在放
  held=512MB target=512MB churn=320MB (搅动中)
```

- `tickServer 调用` 不涨 → Mixin 没挂上（会自动切 `ServerTickEvent` 兜底，`兜底=开`）
- 涨了但 `睡掉 0 tick` → flag 没置起来（咒没开，或被 `maxIntensity` 过滤）
- 睡了但 TPS 还是 20 → 看实测 mspt

---

## 配置

`config/sevencurses-client-v2.toml`（客户端配置，**文件名带 v2**，防止旧默认值覆盖）

```toml
[general]
enabled = true          # 总开关
hud = true              # 右下角状态提示

[glitch]
maxIntensity = 2        # 0=只出 LIGHT，1=含 MEDIUM，2=含 HEAVY
minIntervalTicks = 10   # 两次故障间隔 0.5~2.5 秒
maxIntervalTicks = 50
minDurationTicks = 40   # 单次 2~6 秒
maxDurationTicks = 120
cooldownTicks = 60      # 同种故障冷却 3 秒

[medium.memory_pressure]
holdFraction = 0.25     # 淤积：占 maxHeap 的多少（0~0.45）
churn = true            # 搅动线程（真 GC 卡顿）；关掉就只剩占位

[heavy.tps_spike]
minSleepMs = 60         # 迟世：每 tick 睡多久（400 → TPS 2~3）
maxSleepMs = 200
```

---

## 安全设计（有意为之的取舍）

整活可以，但不能把人玩坏：

- **不真 OOM**：淤积只占 25% 堆（夹 256MB~3GB，硬保证分配后剩 ≥25%），
  搅动线程低空自动歇，撞 `OutOfMemoryError` 立刻收手。
- **不高频闪烁**：`断信` / `假死` 是盖住并保持，不是黑白高频闪（光敏性癫痫风险）。
- **成对还原**：所有改 GL 状态的地方都 HEAD/RETURN 成对注入 + `stop()` 兜底；
  `resetAll()` 会把深度测试、深度写入、shader 颜色全部归位。
- **单次上限**：单次故障最长 400 tick（20 秒），同时只放一个。
- **出口永远在**：`DELETE` 键 / `/curse panic` 随时清空全部状态；
  摘戒指（创造模式）也会立刻触发 panic。
- **会自己认错**：`tps_spike` 十 tick 没见到 Mixin 心跳就自动切兜底通道并留日志。

已知边界：

- 「迟世」只对**单机 / 集成服务器**有效（调度器在客户端；独服不跑我们的代码）。
- 「淤积」是安全的**压力**，不是真 OOM；最狠也不过占 45% 堆。
- 搅动会让 CPU 占用上一个台阶，笔记本风扇会响——设计内。

---

## 自行构建

两个**第三方 jar 不随仓库分发**（版权 + 体积），构建前手动放进去：

```
mixin-libs/mixin-processor.jar                      # Mixin 0.8.5 的 annotation processor
compile_only_depend/curios-forge-5.14.1+1.20.1.jar  # Curios API
```

细节见这两个目录里的 `README.md`。贴图与 logo 以 Base64 存在 `assets-b64/`，
首次构建前跑一次 `bash tools/restore_assets.sh` 还原。然后：

```bash
JAVA_HOME=/path/to/jdk17 ./gradlew build
# 产物 build/libs/sevencurses-forge-1.20.1-<version>.jar
```

环境：JDK 17、Gradle 8.12（`gradle-wrapper.jar` 不入库，用本机 gradle，
或先跑一次 `gradle wrapper`）。

---

## 许可

MIT，见 [LICENSE](LICENSE)。玩得开心，别拿去恶心不认识的人。
