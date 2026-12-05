# 万兽试炼 / Trial of Beasts

一个面向 **Minecraft 1.21.1 / NeoForge 21.1.268** 的数据驱动万兽试炼模组。

打开试炼石板，从本轮出现的对手卡中选择一个，进入由 JSON 定义的战斗。胜利后领取奖励并继续选择下一个对手；失败不会真正死亡，而是收回本次试炼累计获得的奖励、金币和经验。

## 功能

- 通过 `TOBServerConfig` 配置每轮出现 1～12 张对手卡（固定数量或区间随机），支持刷新、选中、开始、离开；超过 3 张时自动出现横向滚动条。
- 对手、数量、血量、攻击、护甲、移速、武器/护甲、药水效果、掉落率全部由数据包 JSON 定义。
- 奖励支持物品、试炼金币、经验；分为战前补给与胜利奖励。
- 失败时拦截致命伤害，玩家原地复活，并回溯本次试炼的累计收益。
- 试炼记录书：记录金币、挑战次数、胜利次数、最佳轮次、累计击杀与每种生物的击杀数。
- 头像支持原版生物实时渲染、自定义 PNG 贴图、物品图标三种方式。
- 内置两张示例配置：`rookie_trials`（新手，固定 3 张）与 `veteran_trials`（进阶，随机 2～4 张），每张配置 6 个对手。
- 新手卡池：南瓜伯爵、潜影拟态者、无名者、沙丘军团、沼泽巡猎者、巢穴幼虫。
- 进阶卡池：劫掠兽首领、唤魔者秘会、蛮兵卫队、沼泽女巫会、处刑官、烈焰审判庭。

## 物品与命令

| 物品 | 获取 | 用途 |
| --- | --- | --- |
| `trial_of_beasts:trial_tablet` 试炼石板 | 创造模式物品栏 / 合成 / `/give` | 右键打开试炼选择 |
| `trial_of_beasts:trial_ledger` 试炼记录书 | 创造模式物品栏 / 合成 / `/give` | 右键查看试炼记录 |

合成（工作台）：

- 试炼石板：8 个金锭围住 1 本书。
- 试炼记录书：1 本书 + 1 个金锭 + 1 个紫水晶碎片（无序合成）。

命令（需要权限等级 2）：

```text
/trialofbeasts open [board_id]   打开默认或指定试炼
/trialofbeasts leave             结束当前试炼（战斗中会判定失败）
/trialofbeasts coins [amount]    查看或设置自己的试炼金币
/trialofbeasts boards            列出已加载的试炼配置
```

示例：

```mcfunction
/give @s trial_of_beasts:trial_tablet
/give @s trial_of_beasts:trial_ledger
/trialofbeasts open trial_of_beasts:veteran_trials
```

## 数据包配置

将 JSON 放在：

```text
data/<命名空间>/trial_of_beasts/boards/<配置名>.json
```

内置文件：

```text
data/trial_of_beasts/trial_of_beasts/boards/rookie_trials.json
data/trial_of_beasts/trial_of_beasts/boards/veteran_trials.json
```

修改后执行 `/reload` 即可重新加载，无需重启游戏。默认打开 `trial_of_beasts:rookie_trials`，不存在时打开第一个加载到的配置。

### 顶层字段

```json
{
  "title": "万兽试炼 · 选择对手",
  "subtitle": "选择你的对手",
  "reroll_cost": 2,
  "arena_radius": 14,
  "choices": []
}
```

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `title` | string | `万兽试炼 · 选择对手` | 界面标题 |
| `subtitle` | string | `选择你的对手` | 界面副标题 |
| `reroll_cost` | int | `2` | 刷新一次消耗的金币 |
| `arena_radius` | int | `12` | 战斗区域半径；玩家离中心超过半径 + 16 判定失败 |
| `choices` | array | 空 | 对手卡列表；数量少于目标卡数时会自动按实际数量生成 |

### 每轮卡数（服务端配置）

每轮出现多少张对手卡由代码中的 `TOBServerConfig` 控制，不写在 JSON 里。首次启动后生成：

```text
serverconfig/trial_of_beasts-server.toml
```

```toml
[trial]
minCardsPerRound = 3
maxCardsPerRound = 3
```

- 两个值相同：固定卡数（默认 3 张）。
- 例如 `minCardsPerRound = 2`、`maxCardsPerRound = 4`：每轮随机 2～4 张（含端点）。
- 最终数量不会超过当前卡池中符合条件的对手数量。
- 修改后需要重启服务器；`/reload` 只重载数据包，不会重读服务端配置。

超过 3 张卡时，选择界面保留 3 张卡的宽度，底部出现横向滚动条；可以拖动滑块、点击轨道，或用鼠标滚轮横向滚动。

### 对手卡字段

```json
{
  "id": "pumpkin_baron",
  "name": "南瓜伯爵",
  "tier": "epic",
  "description": "南瓜田里的旧贵族",
  "note": "南瓜头不会掉落",
  "weight": 10,
  "min_round": 1,
  "portrait": { "type": "texture", "texture": "trial_of_beasts:textures/gui/portraits/pumpkin_baron.png", "scale": 1.0 },
  "mobs": [],
  "supplies": [],
  "rewards": []
}
```

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `id` | string | `option_<序号>` | 唯一 ID，用于选择/存档 |
| `name` | string | 同 `id` | 卡片名称 |
| `tier` | string | `common` | `common` / `uncommon` / `rare` / `epic` / `legendary`，影响颜色 |
| `description` | string | 空 | 卡片描述 |
| `note` | string | 空 | 卡片底部备注（纯展示） |
| `weight` | int | `10` | 随机权重，至少 1 |
| `min_round` | int | `1` | 从第几轮开始可能出现 |
| `portrait` | object | 第一只生物 | 头像 |
| `mobs` | array | 空 | 该卡生成的生物；为空的卡不会被加入列表 |
| `supplies` | array | 空 | 开战立刻发放的补给 |
| `rewards` | array | 空 | 胜利时发放的奖励 |

`tier` 只影响显示颜色，不参与数值计算。

### 生物字段

```json
{
  "entity": "minecraft:zombie",
  "count": 3,
  "name": "南瓜侍从",
  "attributes": {
    "max_health": 24.0,
    "attack_damage": 5.0,
    "movement_speed": 0.24,
    "armor": 2.0
  },
  "equipment": {
    "head": "minecraft:carved_pumpkin",
    "chest": "minecraft:iron_chestplate",
    "legs": "minecraft:iron_leggings",
    "feet": "minecraft:iron_boots",
    "mainhand": "minecraft:iron_sword",
    "offhand": "minecraft:shield"
  },
  "drop_chance": 0.0,
  "effects": [
    { "effect": "minecraft:speed", "duration": 999999, "amplifier": 0 }
  ],
  "baby": false,
  "no_ai": false,
  "silent": false,
  "glowing": false
}
```

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `entity` | string | 必填 | 实体 ID；也接受 `type` / `id` |
| `count` | int | `1` | 生成数量，至少 1 |
| `name` | string | 空 | 自定义名称；空则保留原版名称 |
| `attributes` | object | 空 | 属性覆盖，见下表 |
| `equipment` | object | 空 | 装备槽：`head` / `chest` / `legs` / `feet` / `mainhand` / `offhand` |
| `drop_chance` | float | `0.0` | 装备掉落率；试炼生物的原版掉落与经验始终被禁止 |
| `effects` | array | 空 | 永久/限时药水效果；`duration` 单位为 tick |
| `baby` | bool | `false` | 是否为幼年体（仅 `AgeableMob` 生效） |
| `no_ai` | bool | `false` | 是否关闭 AI |
| `silent` | bool | `false` | 是否静音 |
| `glowing` | bool | `false` | 是否发光 |

支持的属性键（大小写不敏感）：

```text
max_health / health
movement_speed / speed
attack_damage / damage
attack_speed
armor / armour
armor_toughness
knockback_resistance
follow_range
max_absorption
step_height
gravity
flying_speed
scale
```

装备值可以是物品 ID 字符串，也可以是带 `count` / `components` 的物品对象：

```json
"mainhand": { "id": "minecraft:diamond_sword", "count": 1 }
```

### 奖励与补给

补给和奖励使用同一种数组格式：

```json
"supplies": [
  { "item": "minecraft:cooked_beef", "count": 4 },
  { "coins": 2 }
],
"rewards": [
  { "item": "minecraft:golden_apple", "count": 2 },
  { "coins": 15 },
  { "xp": 25 }
]
```

- 只写 `"item": "minecraft:bread"` 时数量默认为 1。
- 物品对象支持 `count` 与 `components`，格式与 1.21.1 的 `ItemStack.CODEC` 一致。
- `coins` 是模组内置虚拟货币，不是原版物品；显示在界面右上角。
- `xp` 直接给予经验点。
- 物品、金币、经验可以放在同一个数组里混合使用。

### 头像

```json
"portrait": { "type": "entity", "entity": "minecraft:phantom", "scale": 1.1 }
```

```json
"portrait": { "type": "texture", "texture": "trial_of_beasts:textures/gui/portraits/pumpkin_baron.png", "scale": 1.0 }
```

```json
"portrait": { "type": "item", "item": "minecraft:diamond_sword", "scale": 1.0 }
```

- `entity`：实时渲染生物，默认取该卡第一只生物。
- `texture`：PNG 路径，必须包含 `textures/` 与 `.png`；可省略命名空间，默认 `trial_of_beasts`。
- `item`：渲染物品图标。
- `scale`：头像缩放，建议 0.6–1.8。

自定义贴图放在：

```text
assets/<命名空间>/textures/gui/portraits/<文件名>.png
```

建议使用 64×64 或 128×128 的方形 PNG。

## 试炼规则

1. 选择一张卡并点击「开始试炼」。
2. 补给立即发放，生物在玩家周围 4–`arena_radius` 格内生成。
3. 全部试炼生物死亡即胜利：发放奖励、累计金币/经验/物品、记录图鉴、轮次 +1，并重新打开选择界面。
4. 玩家受到致命伤害时伤害被取消，判定失败：清除试炼生物，收回本次试炼累计发放的物品、金币与经验，轮次归 1，并重新打开选择界面。
5. 离开战斗区域、切换维度、退出游戏、主动「离开试炼」都会按失败处理（选择阶段主动离开则保留已获得奖励）。
6. 只有玩家背包内的奖励物品能被精确收回；放进箱子、丢出或消耗掉的物品无法追踪。

## 从源码构建

需要 JDK 21。

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat build
```

产物：

```text
build/libs/trial_of_beasts-1.0.0.jar
```

开发环境启动客户端 / 服务端：

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer
```

## 自定义 GUI 材质

选择界面和记录书的背景、卡片、按钮、记录行、滚动条已经全部改为 PNG 材质，Java 代码不再用 `fill` 画底色。直接改下面这些文件即可改变形状和颜色；改源码目录后重新 `build` 即可，不需要改 Java 代码：

```text
src/main/resources/assets/trial_of_beasts/textures/gui/
```

| 文件 | 尺寸 | 用途 |
| --- | --- | --- |
| `select_panel.png` | 420×280 | 选择界面的主面板、外框、标题分隔线；最外 8px 为透明留边 |
| `select_card_<稀有度>.png` | 118×190 | 未选中的对手卡；稀有度为 `common` / `uncommon` / `rare` / `epic` / `legendary` |
| `select_card_<稀有度>_selected.png` | 118×190 | 已选中的对手卡 |
| `select_portrait.png` | 108×56 | 生物头像背后的渐变底 |
| `select_card_hover.png` | 118×190 | 鼠标悬停时叠加的高光线 |
| `select_button_hover.png` | 100×12 | 悬停时对手卡底部按钮的底色 |
| `select_scroll_track.png` | 380×4 | 卡池横向滚动条轨道 |
| `select_scroll_thumb.png` | 380×4 | 卡池横向滚动条滑块（会按卡池长度缩放） |
| `button_leave.png` / `button_leave_hover.png` | 86×20 | 离开试炼按钮 |
| `button_reroll.png` / `button_reroll_hover.png` | 124×20 | 重随按钮 |
| `button_start.png` / `button_start_hover.png` | 150×20 | 开始试炼按钮 |
| `ledger_panel.png` | 360×240 | 记录书面板、外框、两条分隔线 |
| `ledger_row_even.png` / `ledger_row_odd.png` | 328×21 | 记录行，隔行左侧色条不同 |
| `ledger_row_even_hover.png` / `ledger_row_odd_hover.png` | 328×21 | 鼠标悬停时的记录行 |
| `ledger_scroll_track.png` | 3×113 | 滚动条轨道 |
| `ledger_scroll_thumb.png` | 3×14 | 滚动条滑块 |
| `button_close.png` / `button_close_hover.png` | 90×18 | 记录书关闭按钮 |
| `xp_icon.png` | 13×13 | 经验奖励底图（`XP` 文字仍由代码绘制） |

注意：这些是固定尺寸贴图，改尺寸时需要同时改对应界面的布局常量；卡片按稀有度分文件，想改某个稀有度的边框/底色，直接改对应 PNG 即可。

## 已知限制

- 界面文案目前以中文硬编码为主，`en_us.json` 只覆盖物品、提示和聊天消息。
- 试炼生物不会自然消失，失败/离开时会统一清除。
- 没有内置的“后援”逻辑；`note` 只是展示文本，需要的话可以用多组 `mobs` + 效果自行模拟。
- 记录书按玩家存档，不区分维度。
- 试炼金币是独立货币，不进入经济模组。

## 许可

见 `LICENSE.md`。
