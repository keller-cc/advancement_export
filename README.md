# Advancement Export

Fabric **客户端**模组（Minecraft **26.3**）。

联机时客户端不会把成就进度写到本地。本模组用命令把当前客户端已同步的成就进度，以及界面上能看到的说明信息，导出为 JSON，方便查看和备份。

> 本模组**只导出、不写回**。若要改成就，请在有权限的环境使用原版 `/advancement` 等命令。

## 功能

- 导出成就进度（已完成 / 进行中 / 未开始，以客户端已有数据为准）
- 同时导出说明信息：标题、描述、翻译键、框类型、隐藏标记、父成就、requirements、criteria 等（有则写入）
- 可按命名空间过滤（如只要 `minecraft`）
- 设置项：是否导出隐藏成就、是否导出配方解锁成就

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/)（Minecraft 26.3）
2. 安装 [Fabric API](https://modrinth.com/mod/fabric-api)
3. 将 `advancement_export-*.jar` 放入 `.minecraft/mods`

仅需装在**客户端**。

## 用法

```
/exportadv
/exportadvancements
```

按命名空间过滤：

```
/exportadv minecraft
```

打开设置：

```
/exportadv settings
```

### 输出位置

```
.minecraft/advancement_export/<玩家名>_<UUID>.json
.minecraft/advancement_export/<玩家名>_<UUID>_<namespace>.json
```

### 导出字段（摘要）

| 字段 | 含义 |
|------|------|
| 对象键 | 成就 id，如 `minecraft:story/mine_stone` |
| `title` / `description` | 当前语言下界面显示的文本 |
| `title_key` / `description_key` | 翻译键（若有） |
| `frame` | `task` / `goal` / `challenge` |
| `hidden` | 是否为隐藏成就 |
| `parent` | 父成就 id |
| `requirements` / `criteria` | 条件结构（联机时 trigger 细节可能不完整） |
| `progress` / `done` / `completed_criteria` / `remaining_criteria` | 进度 |

### 设置

- **导出隐藏成就**（默认开）
- **导出配方成就**（默认关；`…/recipes/…` 一类技术成就）

## 说明

- 原版玩家存档里的 JSON **只存进度**；标题、描述、图标等定义在数据包 `data/*/advancement/` 中。界面是「定义 + 进度」拼起来显示的。
- 未解锁、仍对客户端不可见的**隐藏成就**，服务端通常不会同步下来，因此无法导出——这是原版可见性机制，不是本模组漏导。
- 联机时完整 trigger 条件往往不会发给客户端，`criteria` 里可能只有名称。

## 依赖

| 项目 | 版本 |
|------|------|
| Minecraft | 26.3 |
| Fabric Loader | ≥ 0.20.1 |
| Fabric API | 与 26.3 对应版本 |
| Java（构建） | 25 |

## 构建

需要 Java 25。

```bash
./gradlew build
```

产物：`build/libs/advancement_export-1.1.0.jar`

## License

MIT
