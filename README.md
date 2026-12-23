# Touhou Little Maid（Orihime）· Minecraft 26.4.1 移植分支

> [!CAUTION]
> **非官方移植 · 实验性 · 上生产线前请先备份存档**
>
> 本仓库是 [Sh1roCu/TouhouLittleMaid-Orihime](https://github.com/Sh1roCu/TouhouLittleMaid-Orihime)（[TartaricAcid/TouhouLittleMaid](https://github.com/TartaricAcid/TouhouLittleMaid) 的非官方 Fabric 移植）的 **26.4.1 社区移植分支**，与官方团队及原作者没有任何关系。
>
> - **请勿把本分支的问题反馈到上游。** 不提供任何担保，可能出现崩溃、渲染异常或存档损坏。
> - 移植改动（版本升级、兼容剥离与回搬、编译修复）由 **AI 在人类指导下**完成，请视为实验性实现：依赖前先审计代码，并在自己的环境中实测。
> - **禁止商业使用**：素材为 CC BY-NC-SA 4.0（见“许可”）。

> [!NOTE]
> 分支名 = Minecraft 版本，当前工作分支 **`26.4`**；基线为 26.3 移植分支（`6726e1c`），并已并入上游 `26.2` 的床位占用修复（`e00c108`）。

## 移植状态

| 项 | 值 |
| --- | --- |
| Minecraft | `26.4.1` |
| Fabric Loader | `0.20.1`+ |
| 依赖版本 | 见 `gradle.properties` |
| 状态 | 实验性可用：已在 Android（FCL + MobileGlues）真机跑通，可正常进存档游玩 |

构建产物由 GitHub Actions 的 `26.4-Snapshot` 工作流在每次推送后自动发布（Release 标签形如 `26.4-snapshot-<日期-时间>`），文件名与 jar 内版本号都带 git 短哈希：

```
touhoulittlemaid-fabric-1.0.0-26.4.1-<短哈希>.jar
```

## 本分支做了什么（相对上游 26.x）

### 修复上游尚未处理的 issue

截至 2026-10-07，上游 open 的 7 条里修了 6 条（第 7 条 `#49` 是 Kaleidoscope 兼容请求，按“兼容先剥离”的方针不做）：

| issue | 现象 | 修法 |
| --- | --- | --- |
| #41 | 相机收纳女仆 / 照片放出后女仆“消失” | 客户端误执行 `discard` → 状态变更仅服务端；放出失败不再消耗物品 |
| #37 | 御币不能在附魔台附魔 | 补 `Enchantable` 数据组件（`.enchantable(22)`） |
| #47 | 手办超过 60 格只剩阴影 | 手办渲染距离提高到 256 |
| #35 | Gecko 模型女仆被抱起时不在肩上 | Gecko 分支补肩部变换 |
| #48 | 坐垫 / 椅子上入睡时视角偏下 | `startSleeping` 前先离开座椅 |
| #5 | 抱起失败后残留坐姿、看着像悬空 | 失败分支清坐姿、停寻路、清动量 |

### 有意保留的“看似死代码”

- **9 个方块实体渲染器的离屏渲染统一返回 `false`**：`shouldRenderOffScreen()` 挡不住 EntityCulling 之类的剔除模组，返回 `true` 只会白多一份每帧提取与提交。这类模型超出方块边界的方块实体应在客户端剔除模组里按 ID 加白名单，而不是靠本模组代码。
- **`InitDataComponent` 里的 `tanks` 数据组件**：代码零引用，但老存档会引用它，删注册会导致 `Missing content detected`；注册保留、功能不搬。
- **储物背包家族**（Tank / CraftingTable / EnderChest / Furnace）不搬回：上游 26.x 已主动砍掉，只剩 4 种纯存储背包。

### 原则

非官方移植，不做复杂定制：凡上游靠其它模组或非官方扩展才有的能力、且本移植没有入口/消费者的，直接删掉。

## 构建

```bash
./gradlew build     # 产物在 build/libs/，取带 git 短哈希的那个（不要取 -sources）
```

- 文件名与 jar 内 `fabric.mod.json` 版本都是 `1.0.0-26.4.1-<短哈希>`；带 `-dirty` 说明工作区有未提交改动。
- 依赖与版本集中在 `gradle.properties`。
- 踩坑记录见 [`docs/porting-26.3.md`](docs/porting-26.3.md)（26.3 阶段；26.4.1 变更待补充）。

## 依赖与兼容

**硬依赖**：Forge Config API Port `26.4.4`。可选：Cloth Config（游戏内改配置）、Mod Menu、Sodium / Iris（开发测试环境保留）。

**已回搬的第三方兼容**（均有 `isModLoaded` 守卫，未安装时入口不显示、自动降级）：

| 兼容 | 说明 |
| --- | --- |
| JEI / Jade | 祭坛配方分类、女仆与方块信息提示 |
| TACZ / 卓越前线 | 持枪任务、弹药来源、枪械状态守卫 |
| Farmer's Delight | 方块食物 |
| Travelers' Backpack / Sophisticated Backpacks | 背包槽位接入、背包当额外容器、XP 泵灌经验 |
| PatPat | 相机与好友交互 |
| Trinkets | 饰品槽位（女仆饰品 GUI 由上游禁用，详见移植笔记） |

**仍未适配**：Create Fly / Ponder、Kaleidoscope Cookery 在 26.4.1 暂无可用 Fabric 版本，26.4 分支按“兼容先剥离”暂移除，待其发布后回搬；Aquaculture 2、SlashBlade、Immersive Melodies、Simple Hats、Improved Mobs、JMC 等因无 26.4.1 Fabric 版本或上游已移除，不做兼容；YSM 动画链随上游一起移除。

> 剥离的初衷是“体积与维护成本”；回搬的判据是“当前 MC 版本有可用 Fabric 版本、且上游 compat 逻辑仍适用”。

## 许可

上游为**双许可**，本分支不改变任何条款，仓库根目录保留两份许可原文：

| 部分 | 许可 | 约束 |
| --- | --- | --- |
| 代码 | **MIT**（`LICENSE-MIT`） | 自由使用 / 修改 / 分发，保留版权与许可声明。Copyright (c) 2019-2025 tartaric_acid |
| 素材 | **CC BY-NC-SA 4.0**（`LICENSE-CC`） | 署名 + 禁止商业性使用 + 修改后以相同许可分发 |

再分发（整合包、二次 fork 等）必须保留两份许可并注明原作者；商业用途不被素材许可允许。

## 致谢

- **tartaric_acid** —— 官方 [TouhouLittleMaid](https://github.com/TartaricAcid/TouhouLittleMaid) 作者
- **Sh1roCu** —— [Fabric 移植](https://github.com/Sh1roCu/TouhouLittleMaid-Orihime) 作者，本分支的直接基线
- 26.3/26.4 移植所用 AI 编码助手：DeepSeek、GLM、Kimi、GPT、Llama
- Sodium、Iris、Trinkets、Cloth Config、Forge Config API Port、Mod Menu、Inventory Profiles Next 等依赖的作者

---

上游说明见 [TartaricAcid/TouhouLittleMaid](https://github.com/TartaricAcid/TouhouLittleMaid) 与其 [WIKI](http://page.cfpa.team/TouhouLittleMaid/)。
