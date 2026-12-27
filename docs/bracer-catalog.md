# 万相护臂目录

把 JAR 里的 `data/createdelightcore/recipes/tool_abilities/bracer.json` 整份复制到整合包的
`kubejs/data/createdelightcore/recipes/tool_abilities/bracer.json`。修改后执行 `/reload`，
重新打开护臂菜单。整个目录是一条锻造配方，覆盖时请保留 type、版本和 Curios 条件。
服务端过滤缺失依赖与停用项后通过配方包同步。客户端与服务端应使用相同版本的 CDC。
如果整本目录都消失，请查看服务端日志中该配方 ID 的解析错误。

## 修改目录

- 分类和工具数组顺序决定菜单与详情顺序。name、heading、description 可写翻译键或直接写文本。
- 分类 id 与工具 id 组成存储键。不要把旧 id 分配给新工具。删除或设置 enabled 为 false 会隐藏条目，历史物品数据保留。
- item 是锻造添加物和默认图标。一个物品只能使用一次。requires 填来源模组 ID。
- manual 分类中 selectable 为 true 的工具各有按钮。auto 目前用于 wrench，整类只显示一个按钮。扳手右键按 priority 从小到大尝试，原模组的事件仍遵循 Forge 顺序。
- projection 控制手部虚影。gui 仅在 nature、explorer 两个搜索适配器上开启。新增原模组的特殊 GUI 或事件处理需在 Java 注册对应行为。
- create 的 forge_wrench 能力还要求实际工具属于 forge:tools/wrench。移除此能力关闭护臂的 AE2 通用扳手桥接。不会修改真实手持物或整合包其他配方。

## HUD

省略 hud 或关闭 enabled 即不显示。order 越小越靠左，active_only 默认关闭。
renderer 可选 item 或 meteorite。panel 可省略。同侧面板向下排列，宽度按可用空间收窄。
每行按 [左字段, 右字段] 排列。空字符串留空，text: 后可接文本或翻译键。
所有来源均支持 name、durability（剩余耐久）、max_damage（最大耐久）。
structure 和 biome 读取对应搜索罗盘，支持 status、target、coordinates、distance。
搜索中或未找到时使用 pending_rows，可显示 radius_label 与 radius。
原模组禁止显示坐标时，坐标与距离保持空白。

例如，向任意 manual 分类的 tools 数组加入以下条目，就能安装一个仅供显示的时钟。
此例会在 HUD 右侧显示一行文字，不会添加模式按钮。

```json
{
  "id": "clock",
  "item": "minecraft:clock",
  "adapter": "display_only",
  "selectable": false,
  "description": "显示时间",
  "hud": {
    "order": 60,
    "renderer": "item",
    "panel": {
      "source": "item",
      "side": "right",
      "width": 105,
      "scale": 0.85,
      "rows": [["name", "text:时间"]]
    }
  }
}
```
