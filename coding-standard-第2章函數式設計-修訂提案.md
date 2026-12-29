# Java 開發規範第 2 章修訂提案

供審閱，尚未套用。下方第 2 章可直接替換原 `2.1` 與 `2.2` 所在章節。範例採用[展覽發布案例](verifiable-business-logic/examples/java/README.md)的型別，正式規範只需保留章節本文。完整設計動機與人、AI 的不同閱讀路徑留在[設計文章](verifiable-business-logic/docs/functional-thinking.md)。

---

## 2. 函數式設計與副作用邊界

**優先讓業務判斷能獨立閱讀、重播與驗證。** 人可以從領域名稱找到規則，AI 或其他維護者可以沿著輸入、函數與回傳值追蹤影響。程式審查時，雙方應能用同一筆資料解釋結果與原因。

### 2.1 明列輸入與結果

- **Data First**　先找兩個應有不同答案、目前卻無法區分的案例。補齊必要事實。例如內容換版後，僅有「已核准」就不夠，還需核對核准對象、版本和通路。
- **Pure Function**　判斷用到的時間、政策、權限等事實由外層取得，以固定值傳入。相同輸入應得到相同結果，且判斷過程不寫入外部狀態。集合及元素需避免被外部修改。
- 後續需要解釋或稽核時，保留決定、理由與來源。明確區分資料不足、業務拒絕及執行故障。只需要一個布林答案時，可直接使用具名方法或 `Predicate<T>`。

### 2.2 依業務關係選擇寫法

| 關係 | 建議 |
| --- | --- |
| 鍵對應固定結果 | `Map<K,V>` 或 `switch` |
| 輸入決定採用哪個行為（Function Dispatch） | 少量固定分支用 `switch`。需替換或重複套用時，可用 `Map<K,Function<X,Y>>` 或既有 Strategy。明訂未知鍵的處置 |
| 前一步輸出交給下一步（Composition） | 一次性流程可直接呼叫具名方法。重用或替換組合時可用 `andThen` 或 `compose` |
| 多項限制同時成立 | 保留各自的理由，明訂優先權、是否可交換順序及空集合的意義 |
| 後一步依賴前一步（Explicit State） | 用 `step(state, event)` 回傳下一狀態及可能的命令。依序套用，將外部執行留在外層 |

只用一次時，直接呼叫 `decide(facts, policy)`。同一政策要用在多筆資料或交給別的函數時，可以先固定政策，回傳判斷函數。`Policy` 在此是固定的政策版本，`Decision` 保留判斷依據。

```java
static Function<Facts, Decision> under(Policy policy) {

    return facts -> decide(facts, policy);
}

static List<Decision> inspect(List<Facts> inputs, Policy policy) {

    return inputs.stream().map(under(policy)).toList();
}
```

若呼叫端只需要最後的決定，可以組合 `under(policy).andThen(Decision::verdict)`。若還要比較退件原因，應保留完整 `Decision`。

### 2.3 Stream、Lambda 與迴圈

- 集合的轉換、篩選和聚合可用 Stream。單一物件經過多個步驟，通常直接呼叫方法即可，無須包成 `Stream.of(request)` 再取第一筆。
- Lambda 適合短小、意圖明確的行為。需要反覆解釋條件時，抽成有業務名稱的方法。避免捕捉會變動的請求、設定或共享集合。
- 有先後相依、提早停止或逐筆錯誤處置時，優先考慮循序迴圈。不可把必要寫入、稽核或送單藏在 `map`、`filter`、`peek` 中。
- 具名中間值若能表達規則或證據，可以保留。有副作用的流程，應能直接看出執行順序及失敗處置。

### 2.4 Wrapper 與外部操作

計時、日誌、資料庫、訊息與網路呼叫屬於外層操作。可以用 `Supplier`、`Consumer` 或具名 Wrapper 清楚表達包裝順序。讀取時鐘、寫入日誌的 Wrapper 仍有副作用。

- 非必要的計時與監測回呼失敗時，保留業務結果與原始例外，另行回報監測問題。強制稽核失敗的處置依業務契約決定。
- 同步 Wrapper 只能直接觀察方法呼叫的範圍。若回傳 `Mono` 或 `Flux`，要依訂閱、完成、錯誤及取消事件量測實際執行。
- 重播判斷不能再次觸發外部操作。命令已建立、已送出、已確認完成和結果未知應按需要分開建模。

### 2.5 變更隔離（Change Isolation）

修改業務規則時，依影響範圍選擇案例，分別核對決定、理由及外部動作。重構應維持原先約定的可觀察行為。需求變更則先寫明哪些輸入允許出現哪些差異。

1. 一筆應該改變的輸入，以及相鄰但必須維持原判的輸入。
2. 一筆多項條件同時命中或證據缺漏的案例。
3. 涉及外部動作時，補上重複請求、結果未知或晚到回報等相關情境。

答案由需求與案例獨立給出。讓人或 AI 寫測試時，避免直接使用被測的判斷函數產生預期值。

---

**配套編輯建議**　目錄改為「2. 函數式設計與副作用邊界」。現有目錄把 Stream 列成第 5 章，實際內容在第 2 章。可將 Stream 的入口指向 `2.3`，讓第 5 至 8 章依序對應錯誤處理、測試規範、Package 結構建議、程式碼風格。建議在 `1.1` 保留「中間值能清楚表達業務語意」這個例外。

**核對依據**　[Java Function](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/function/Function.html) 說明函數組合。[Stream 的副作用說明](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/stream/package-summary.html) 解釋中間步驟可能被省略。[JLS 14.20.2](https://docs.oracle.com/javase/specs/jls/se21/html/jls-14.html#jls-14.20.2) 說明 `finally` 再拋出例外可能取代原有結果。[Reactor Mono.doFinally](https://projectreactor.io/docs/core/release/api/reactor/core/publisher/Mono.html#doFinally(java.util.function.Consumer)) 涵蓋完成、錯誤與取消。
