# 一起找出不能再化簡的地方

最有幫助的貢獻是一個具體的反例、另一個產業的案例，或一個更簡單、仍能通過相同驗收的實作。使用自然語言就能參與。

可以直接[開一則 Issue](https://github.com/Jeff-dr-Tsai/verifiable-business-logic/issues/new?template=counterexample.md)。例如在[字幕規則](docs/logical-simplification.md)中，哪一種新需求會讓我們必須重新考慮發布資格？請指出哪兩筆原本可以合併的情境，現在必須有不同答案。

English contributions are welcome. [Open an issue](https://github.com/Jeff-dr-Tsai/verifiable-business-logic/issues/new?template=counterexample.md) with a small fictional example, the expected outcome, and the assumption it challenges. No code is required.

## 可以直接貼到討論串的格式

```text
我想挑戰的原則或假設
在我的情境，誰必須做什麼決定
最小輸入或兩段容易混淆的歷史
依照這份提案會得到的結果
我認為合理的結果及理由
需要補的事實、例外或不同的組合方式
有沒有更簡單的解法
```

請使用能公開的合成資料。省去組織、客戶、人員、內部服務位置與實際工單內容。討論範例只需保留會影響判斷的部分。

## 四個值得爭論的問題

1. **規則的順序有價值時，怎麼組合？** 假設館長能豁免署名待確認，卻無權豁免核准版本不符。你會在哪裡表示這個差異？
2. **誰決定需要哪些輸入？** 如果代理人在按下發布後、外部服務接收前失去委託，應以哪個時刻的身分判斷？哪個元件必須看見這項事實？
3. **何時傳統設計更清楚？** 如果改用一個簡單的領域方法或現有 Strategy 就能維持相同契約，請比較可讀性、修改範圍與測試成本。
4. **哪些抽象值得留下？** 當 AI 也參與維護時，哪一個原本方便團隊分工的抽象仍然有用？曾經拿掉哪一層，才發現它保護了一條沒有寫下來的約定？

## 讀者如何重現你的主張

- 討論語意時，列出正例、反例和一個容易誤改的鄰近案例。
- 討論實作時，列出版本、執行步驟和有意改變的觀察結果。可沿用[決策契約](templates/decision.md)。
- 討論 AI 協作時，說明提供給模型的資料、獨立驗收條件和實際結果。人與 AI 都可能從同一段文字推出同一個錯誤答案。
- 若提出新的抽象，請展示它消除了哪一種重工，以及帶來什麼代價。

若提交 Pull Request，請說明修改的是業務規格、實作還是文件。修改 Java 範例時，請依[驗證步驟](docs/verification.md)執行測試，附上結果與預期差異。純文件討論只需指出相關段落。
