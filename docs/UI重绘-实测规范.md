# MoePal 设计规范实测（TsinhoLink 采用）

> 目的：把「照着感觉仿」换成「按像素抄」。下面每个数字都是从 MoePal 实机截图（`859×1920`，源自 `1080×2400 @2.625`，
> 缩放后 **2.087 px/dp**）逐像素量出来的，不是目测。

## 1. 能从 APK 里拿到什么 / 拿不到什么

| 项 | 结果 |
|---|---|
| 框架 | Flutter（`lib/arm64-v8a/libapp.so` + `flutter_assets`） |
| 自定义字体 | **没有**。`FontManifest.json` 只有 `MaterialIcons` 与 `cupertino_icons` → 正文用系统字体（Android=思源/苹方类） |
| 图标资源 | `assets/图标/*.png` 16 个网盘 logo（115/123/ali/baidu/cili/ctfile/feijipan/lanzous/pikpak/quark/tianyi/uc/weiyun/wopan/xunlei/yidong）+ `guangya.png` |
| 图片/插画 | 无（`assets/images` 是空目录）→ 界面里没有任何插图，全靠排版 |
| 颜色/圆角/字号 | **取不到**（release 版 UI 编译进 AOT 快照，`Color(0xFF…)` 变成整数常量，没有可读字符串）→ 只能像素实测 |

结论：MoePal 的"高级感"不来自素材，而来自**极简层次 + 严格一致的度量**。这也解释了为什么之前"照着截图仿"会怪——
抄了元素、没抄度量。

## 2. 实测色板

| 用途 | 实测值 | 说明 |
|---|---|---|
| 页面底色 | `#FFFFFF` | 纯白，不是灰 |
| 卡片填充 | `#FFFFFF` | 与底色同白 |
| 卡片描边 | `#E5E5E5` | **1px 描边代替阴影**，界面是平的 |
| 行分隔线 | `#F3F3F3` | 比描边更淡 |
| 正文墨色 | `#111111` | 不用纯黑 |
| 次要字 | `#8C8C92` | 中灰 |
| 占位字 | ~`#BFBFC6` | 更淡 |
| 强调蓝（信息/链接） | `#0078F8` | 首页问候语、淡底 chip 文字 |
| 淡蓝底 chip | `#E4F0FC` | `#0078F8` 的 10% 底 |
| 主色靛蓝（返回箭头/主操作） | `#5850D0` | TsinhoLink 取 `#4F55D9` 与引导页统一 |
| 开关绿 | `#55B075` | Material 绿，非品牌色 |

## 3. 实测量度

| 项 | 像素 | dp/sp |
|---|---|---|
| 页面左右边距 | 39px | **≈19dp → 取 20dp** |
| 卡片圆角 | 25px | **≈12dp** |
| 设置行高（标题+副标题） | 145–156px | **≈70–75dp** |
| 顶栏标题字高 | 38px | **≈18sp Bold** |
| 行标题字高 | 32px | **≈16sp SemiBold** |
| 行副标题字高 | ~24px | **≈12–13sp Regular** |
| 分组标题（"下载设置 / 外观"） | 小灰字 | 13sp、`#8C8C92`、无竖线无加粗 |

## 4. 结构约定（MoePal 实际做法）

1. **顶栏**：居中粗标题（18sp），左侧返回箭头（主色），右侧图标；没有副标题。
2. **设置**：分组小灰字 + 白卡（描边、12dp）+ 行内 `16dp` 边距；行 = 标题 + 副标题 + 尾部 chevron/Switch；**没有前置图标**。
3. **网盘列表**：每行 = 品牌 logo（原图，44dp 左右）+ 名称（16sp 粗）+ 状态灰字 + 右侧 `⋯`。
4. **输入页**：一整块白卡，内含「链接输入 → 分割线 → 附加输入 → 通栏主按钮」；禁用态按钮是中性灰。
5. **弹窗**：iOS 风格白卡，标题居中加粗，正文灰字，底部按钮分主次。
6. **列表筛选**：胶囊 chip，选中态用主色淡底 + 主色字，未选中是浅灰底。

## 5. TsinhoLink 落地映射（`ui/theme/Ds.kt`）

`TshinSpace` gutter=20 / card=16 · `TshinRadius` card=12 / tile=10 / button=12 · `TshinCard` = 白卡 + 1px `outline` + **零投影**
· `TshinSectionHeader` = 13sp 灰字（无竖线） · `TshinIconTile` = 38/40dp `surfaceContainerHigh` · `TshinChevron` 20dp `#E5E5E5`
· `TshinPrimaryButton` 50dp/12dp · `ListGroupGap` = 8dp（白底上 1dp 缝看不见，故用独立卡）
