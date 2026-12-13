# AFK 巡邏（AFK Patrol）

一款為 Minecraft Java Edition 開發的 Fabric 客戶端自動巡邏模組。

透過自訂巡邏座標、移動時間與內建 GUI，讓玩家能設定固定巡邏路線，並依照設定自動循環執行。

可協助玩家搭配藍圖＆打印機模組製作地圖繪地毯鋪設。

---

## 專案資訊

| 項目 | 資訊 |
|---|---|
| 模組名稱 | AFK 巡邏（AFK Patrol） |
| 目前版本 | 0.3.1 |
| 遊戲版本 | Minecraft 26.1.2 |
| 模組載入器 | Fabric |
| 開發語言 | Java |
| 執行環境 | Client-side（客戶端） |
| 作者 | 辰辰 |

## 功能介紹

- **自動巡邏：** 依照設定的巡邏路線自動移動。
- **自訂路線：** 可設定巡邏座標及移動時間。
- **循環執行：** 完成指定路線後，可持續循環巡邏。
- **內建 GUI：** 透過遊戲內設定介面管理巡邏功能。
- **手動控制：** 可自行啟動或停止自動巡邏。
- **透明度設定：** 可調整 GUI 顯示透明度。
- **方向設定：** 支援南、北側移方向設定。
- **快捷鍵設定：** 可自訂功能快捷鍵。


## 操作快捷鍵

| 按鍵 | 功能 |
|---|---|
| F8 | 開啟設定選單 |
| F9 | 開始自動巡邏 |
| F10 | 停止自動巡邏 |
| ESC | 關閉設定選單 |

## 安裝需求

請先確認已安裝以下環境：

- Minecraft Java Edition 26.1.2
- Fabric Loader 0.19.3 或更新版本
- Fabric API（需相容 Minecraft 26.1.2）
- Java 25 或更新版本

## 安裝方式

1. 安裝符合版本需求的 Minecraft 與 Fabric。
2. 安裝相容的 Fabric API。
3. 下載 AFK Patrol 的 `.jar` 安裝檔。
4. 將 `.jar` 檔案放入 Minecraft 的 `mods` 資料夾。
5. 啟動 Minecraft，即可使用模組。

## 下載位置

V0.3.1-https://github.com/ChenChen-Wei/AFK-Patrol/releases/download/V0.2.3/AFKPatrol-0.3.1.jar

V0.3.0-https://github.com/ChenChen-Wei/AFK-Patrol/releases/download/V0.2.3/AFKPatrol-0.3.0.jar

V0.2.3-https://github.com/ChenChen-Wei/AFK-Patrol/releases/download/V0.2.3/AFKPatrol-0.2.3.jar

## 使用注意事項

- 本模組為客戶端模組。
- 使用多人伺服器前，請先確認伺服器管理員是否允許使用。
- 請遵守各伺服器的遊戲規範。
- 不同伺服器可能有不同的自動操作限制。

## 版本更新紀錄

### v0.3.1
- 修正部分GUI顯示內容

### v0.3.0
- 新增自動記錄巡邏起點。
- 巡邏結束後自動返回起點。
- 新增 5 秒倒數及自動開始下一輪。
- 改善南、北側移及移動距離控制。
- 修正 GUI 文字、按鈕、座標輸入及快捷鍵顯示問題。
- 保留原有快捷鍵操作功能。

### v0.2.3
- 更新設定介面。
- 調整 GUI 版面與操作方式。
- 新增巡邏座標手動輸入功能。
- 改善設定介面的操作體驗。
- 調整巡邏視角鎖定功能。

## 作者資訊

**作者：辰辰**

專案名稱：AFK Patrol

本專案持續開發中，功能與介面可能隨版本更新而調整。

如發現問題或有功能建議，歡迎透過 GitHub Issues 回報。
