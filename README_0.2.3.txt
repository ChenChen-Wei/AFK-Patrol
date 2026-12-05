AFK Patrol 0.2.3 source package
Target: Minecraft 26.1.2 / Fabric Loader 0.19.3 / Java 25

Changes:
- Four GUI categories: 模組說明 / 自動巡邏 / 按鍵設定 / 其他設定.
- Patrol coordinates, south duration, and loop option are editable.
- GUI/start/stop key bindings can be reassigned with duplicate-key prevention.
- GUI opacity range is 0-100%; 0% removes the panel and full-screen overlay fills while text and border remain.
- Settings are saved to .minecraft/config/afk_patrol.properties.
- Footer actions are wired: start, stop, save, restore defaults.
- Original west/south/east/south patrol sequence retained.
- Patrol tick handler returns immediately when inactive.

Build on Windows from this folder:
  gradle build
Output:
  build\libs\afk-patrol-0.2.3.jar

IMPORTANT:
This source package has not been compiled against the user's local Minecraft 26.1.2 runtime in this environment. Run `gradle build` first. If compilation fails, provide the complete error output before installing the jar.
