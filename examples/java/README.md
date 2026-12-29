# Java 範例｜追蹤一次發布決定

[回首頁](../../README.md) · [測試用的業務答案表](../../docs/verification.md) · [函數式思想與兩種讀法](../../docs/functional-thinking.md)

只有兩個檔案。[Publishing.java](exhibit/Publishing.java) 放業務邏輯和狀態轉換，[Verify.java](exhibit/Verify.java) 放獨立預期與檢查。從儲存庫根目錄執行以下指令。

```shell
javac --release 21 -encoding UTF-8 -d out examples/java/exhibit/Publishing.java examples/java/exhibit/Verify.java
java -cp out exhibit.Verify
```

第一行列出改判的輸入，接著三行 `PASS` 分別確認政策差異、錯誤化簡的反例，以及命令和回報的處理。第二行的 `7 reason sets missed` 是刻意讓「原本通過才查字幕」漏掉七筆理由。可對照[完整推導](../../docs/logical-simplification.md)。

## 沿著這一筆輸入走

展品 `poster` 第 8 版要上公開網站。同一項目、版本、通路已核准。編輯具備發布資格，署名確認完畢，影片的字幕仍未確認。

```text
Facts
  current          Edition("poster", 8, PUBLIC)
  approved         Edition("poster", 8, PUBLIC)
  mayPublish       true
  creditConfirmed  true
  media            Video(false)
```

| 位置 | V1 | V2 |
| --- | --- | --- |
| `common` | 無共用限制命中 | 無共用限制命中 |
| `checkMedia` | 選到公開影片的 V1 函數 | 選到公開影片的 V2 函數 |
| `Decision.reasons` | 空集合 | `CAPTION_PENDING` |
| `Decision.verdict()` | PASS | REVIEW |
| 對 Ready 發出一次 `request` | Pending，帶一個 Publish 意圖 | 保留 Ready，沒有命令 |

接著只把核准版號改回 7。這時兩版都拒絕。V2 會同時留下 `APPROVAL_MISMATCH` 與 `CAPTION_PENDING`。順序不影響判斷，對外呈現需要固定排序時另行處理。

## 六項原則各在哪裡

| 原則 | 讀哪裡 | 改動練習 |
| --- | --- | --- |
| Data First | `Edition`、`Facts`、`Media` | 若同版號可以覆蓋檔案，還少哪個識別？ |
| Pure Function | `decide`、`Decision.verdict` | 在不同時刻重播同一份資料，預期應一致 |
| Function Dispatch | `checkMedia`、`publicVideo` | 比較加入新媒體與加入政策 V3，要改哪些位置？ |
| Composition | `common`、`Stream.concat` | 試著只留下第一個命中理由，找出會漏掉的案例 |
| Explicit State | `request`、`observe` | 讓未知結果再次自動送出，觀察哪個檢查先失敗 |
| Change Isolation | `Verify.verifyMatrix`、`verifyBoundaries` | 把 V2 套到館內影片，檢查最先出現的範圍外差異 |

## 哪些地方刻意簡化

- 這是一次性範例。只有 `Verify.main` 進行輸出。政策與資料都在記憶體內，沒有執行真正的發布命令。
- 每個輸入都是已由可信來源整理的合成值。呼叫端必須提供非空物件與有效識別。正式入口需要另外處理格式、存取控制和資料取得失敗。
- `Ready` 只代表手邊有一份可判斷的快照。例子假設請求當下快照仍有效。實際環境要在請求時重新確認版本與權限。
- `Decision` 保留完整輸入供比較。正式產品應設計專用的對外資料和稽核紀錄，避免直接回傳或記錄整份物件。
- 任何檢核都可能寫錯。資料型別會幫忙縮小可見範圍，獨立答案、程式審查和外部整合測試各自仍有責任。
