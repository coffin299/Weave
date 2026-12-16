# ベンチマーク結果

サーバーのMSPTは未計測である。このファイルのJMHは、コアの処理時間であって、ゲームサーバーが速くなった根拠ではない。

## 条件

比較対象として予定しているのは、素のNeoForge、Weaveの計測のみ、Region、Regionとエンティティ、Regionとブロックエンティティ、Regionと工業グラフである。同じワールド、同じMOD、同じJVM、同じプレイヤー数で測る。

指標は MSPTのp50/p95/p99、平均TPS、最低TPS、CPU、スレッド別CPU、ワーカー稼働率、タスク待ち、Tickバリア待ち、GC停止、ヒープ、安全性違反、ワールド整合性。

これらは未実施。

## JMH

実行日: 2026-12-16。コマンドは `:weave-benchmarks:jmh`。

- JMH 1.37
- JDK 21.0.13.1、OpenJDK 64-Bit Server VM、Eclipse Adoptium（toolchain）
- モード: Average time
- ウォームアップ 1回 × 1秒、計測 2回 × 1秒、フォーク 1
- 単位: マイクロ秒/回
- 誤差欄は空だった。反復が2回のため、ばらつきの信頼区間としては扱わない

| ベンチマーク | 内容 | 計測1 | 計測2 | 表示された平均 |
| --- | --- | --- | --- | --- |
| `GraphCompileBenchmark.compile` | 64ノードの直列依存をトポロジカルソート | 19.494 us/op | 19.660 us/op | 19.577 us/op |
| `QueueSubmitBenchmark.submitAndAwait` | 4ワーカーのプールへ空タスクを投入し、完了を待つ | 24802.785 us/op | 24357.379 us/op | 24580.082 us/op |

キューの数値は、投入だけでなくワーカーの実行と完了待ちを含む。キュー単体の所要時間ではない。

## 専用サーバー

2026-12-16 に `:weave-neoforge:runServer` で起動した。ワールド準備のログは `Time elapsed: 2882 ms`、その後 `Done (5.379s)`。これは起動時間であり、定常状態のMSPTではない。

初期化ログは `workerCount=6 regionEnabled=false graphEnabled=false`。既定ではリージョン経路とグラフ経路は無効だった。

GameTestは別実行で、必須テスト1件が成功した。負荷測定ではない。
