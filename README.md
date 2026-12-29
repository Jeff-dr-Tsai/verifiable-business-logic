# 可驗證的企業邏輯設計

**Designing Verifiable Business Logic**　·　研究討論稿 v0.1　·　[English overview](README.en.md)

> 一支要上公開網站的影片，主管核准的是第 7 版，編輯換成了第 8 版。字幕也還沒確認。既然今天一定不能發布，還要檢查字幕嗎？

如果只問「能不能發布」，查到核准版本不符就可以停下來。可是編輯希望一次補齊所有問題。提早停止，可能讓他重新送審後才發現還得補字幕。

**一條規則能簡化到什麼程度，取決於我們要保留哪些答案。** 這份研究從業務人員描述的情境出發，找出重複的判斷，再用獨立案例檢查化簡前後是否仍保留必要的決定、理由和動作。

[閱讀推導](docs/logical-simplification.md) · [執行 Java 範例](examples/java/) · [提出反例](https://github.com/Jeff-dr-Tsai/verifiable-business-logic/issues/new?template=counterexample.md)

## 八種情境，需要幾條規則？

虛構的文化館同時經營館內看板和公開網站。舊政策 V1 檢查發布資格、核准版本、署名和媒體格式。新政策 V2 要求編輯在公開影片的字幕尚未確認時，補做人工覆核。

| 相同的公開影片，字幕都未確認 | V1 | V2 | 實際差異 |
| --- | --- | --- | --- |
| 有資格，版本吻合，署名已確認 | PASS | REVIEW | 暫停發布，等待覆核 |
| 同上，但署名待確認 | REVIEW | REVIEW | 維持覆核，多一項理由 |
| 有資格，但只核准了舊版 | DENY | DENY | 保留版本不符，也記下字幕待確認 |

固定「公開影片、字幕未確認」，把發布資格、核准匹配、署名確認的八種組合排在一起。逐筆劃掉舊版已有的理由，剩下的都是同一項。把只差一個條件的情境配對，便能依序消去這三個條件，將八種情境合併成一條字幕規則。

**字幕規則可以忽略資格，整體發布決定仍然需要資格。** 換成館內影片，字幕規則就不再適用。[從情境枚舉到邏輯化簡](docs/logical-simplification.md) 展開了每一步配對與反例。

把八種共用事實與八種通路、媒體條件交叉，共有 64 組輸入。以下兩次比較回答不同問題。

| 比較 | 理由集合不同 | 最終決定不同 |
| --- | ---: | ---: |
| V1 與 V2，改版影響了誰？ | 8 | 1 |
| V2 與「原本通過才查字幕」，這個簡化會漏掉什麼？ | 7 | 0 |

「原本通過才查字幕」能答對全部 64 筆決定，卻有 7 筆漏掉補正理由。這些數字只適用於[本例的預期表](docs/verification.md)。

## 親手驗證

使用 JDK 21 或更新版本，在本目錄執行以下兩行。只用 Java 標準函式庫，不連外部系統。

```shell
javac --release 21 -encoding UTF-8 -d out examples/java/exhibit/Publishing.java examples/java/exhibit/Verify.java
java -cp out exhibit.Verify
```

第一行結果列出唯一改判的輸入。接著會看到以下摘要。

```text
PASS 64 inputs x 2 policies | 8 reason sets changed | 1 verdict changed
PASS shortcut comparison | 7 reason sets missed | 0 verdicts changed
PASS approval scope, command identity, duplicate request, uncertain outcome, replay
```

試著把 [Publishing.java](examples/java/exhibit/Publishing.java) 中 `Decision.verdict()` 改成永遠回傳 `DENY`，重新編譯再執行。這個錯誤實作也能滿足「增加限制不能放寬判斷」，但會被 [Verify.java](examples/java/exhibit/Verify.java) 的獨立答案攔下。**能證明一條性質，仍得確認那條性質足以回答業務問題。**

## 先定義函數，再選擇實作

先圈出要回答的業務問題。「局部」指的是問題的邊界，範圍可以小到一條字幕規則，也可以大到一整套授權系統。

> 利用枚舉理解問題，利用數學推導解法，再利用枚舉驗證解法。

這裡刻意區分兩個詞。**函數**描述給定事實與政策時，應該得到什麼結果。**函式**是實現這個關係的一種程式寫法。相同的業務定義也可以交給一段 `if`、既有的 Strategy 或 SQL。選擇實作時，再比較人的閱讀成本、AI 需要的上下文和程式的執行成本。

有兩個方向可以一起檢查。

- **補足事實。** 先核准第 7 版再換成第 8 版，和換版後才核准第 8 版，都可能顯示「已核准」。要分辨兩者，就得知道核准對象、版本與通路。
- **消去依賴。** 先固定要回答的問題。若在約定範圍內改變某項事實，答案始終相同，就可以讓這條規則少讀一項資料。

## 六項原則

這六項工程原則有一個共同目標，讓人和 AI 都能做**局部推理（Local Reasoning）**。例如，外層仍可以提供「申請發布」這個業務介面。要解釋一筆退件，只要沿著事實、規則和理由往回看，就能指出哪一步擋下了它。

| 原則 | 目的 | 在程式審查時問一句 |
| --- | --- | --- |
| **Data First** | 優先定義業務事實及資料結構 | 哪兩種本應有不同答案的情況，現在長得一模一樣？ |
| **Pure Function** | 固定完整輸入，重現相同結果 | 明天重播，會不會偷偷讀到今天以後的設定或時間？ |
| **Function Dispatch** | 根據資料選擇適用的行為 | 找不到處理方式時，誰會知道？ |
| **Composition** | 透過明確的運算規則組合行為 | 交換順序、重複套用、同時命中時，各自應當發生什麼？ |
| **Explicit State** | 狀態透過輸入與回傳值傳遞 | 發出請求與確認完成之間，系統記得什麼？ |
| **Change Isolation** | 每次變更都能驗證影響範圍 | 哪些輸入可以改判，哪些連理由都應該相同？ |

## 自足性與自洽性

> **Please don't SWARM IT just to return a boolean.**

你問「這支影片能發布嗎？」一群 AI 分頭追完所有呼叫，回來說「不能」。你再問「為什麼？」它們又出發了。

**自足性（Self-containment）**　外層先備妥事實與政策版本，交給 `decide(facts, policy)`。要解釋昨天的決定，拿當時的輸入和對應版本的規則就能重算，無須沿著呼叫鏈再查一次今天的權限與設定。

**自洽性（Self-consistency）**　`Decision` 保留事實、政策版本與理由，再由理由推導最後的決定。只要「核准版本不符」仍在，補好字幕也不會讓第 7 版的核准突然適用於第 8 版。

審查時可以做個小實驗。把這筆決策交給下一位同事或 AI，看他能否就地說明為什麼不能發布，以及改變哪項事實才會改判。即使能重算出相同的答案，仍要用[獨立案例](docs/verification.md)核對規則本身是否正確。

## 從哪裡繼續讀

| 想解決的問題 | 文件 |
| --- | --- |
| 先從哪兩筆業務資料找出缺少的事實？ | [決策模型、理由合併與狀態轉換](docs/model.md) |
| 如何從八筆需求推導一條規則？ | [從情境枚舉到邏輯化簡](docs/logical-simplification.md) |
| 怎麼發現決定正確、理由卻錯了？ | [預期表與刻意改錯的實驗](docs/verification.md) |
| 人和 AI 如何從不同起點核對同一筆決定？ | [函數式思想與兩種讀法](docs/functional-thinking.md) · [討論緣起](docs/discussion.md) |
| 怎麼放進既有服務、評估維護成本？ | [導入與取捨](docs/adoption.md) · [Java 開發規範範例](docs/java-guidelines.md) |

## 邀請你推翻這條規則

如果業務補上一句「沒有發布資格的人不應看到字幕問題」，你會修改內部決策，還是只改畫面顯示？找一筆能分辨兩種做法的案例，說明下一位接手的編輯應該看到什麼。

歡迎用[一則 Issue](https://github.com/Jeff-dr-Tsai/verifiable-business-logic/issues/new?template=counterexample.md) 提出反例、其他行業的案例，或更簡單的等價寫法。自然語言即可。也可以參考[參與方式](CONTRIBUTING.md)與[決策契約模板](templates/decision.md)。

本文與範例由人與 AI 協作整理，使用虛構資料。範例只計算判斷與狀態轉換，沒有實際發布內容。跨程序併發、外部交付及人與 AI 的維護效率仍需另行驗證。

## 授權

本專案的研究文件與範例程式採用 [MIT 授權](LICENSE)。
