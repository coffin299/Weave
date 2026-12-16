# 実装状態

更新日: 2026-12-16。数値は実行ログから転記した。未計測のサーバー性能は書いていない。この表の「完了」は、その項目の確認が通ったという意味であり、Weave全体の完成ではない。

| 項目 | 状態 | メモ |
| --- | --- | --- |
| Gradleマルチプロジェクト | 完了 | Java 21 toolchain、ModDevGradle 2.0.150、NeoForge 21.1.268 |
| weave-api | 完了 | リージョン、グラフ、タスク、互換性の型 |
| Worker Pool | 完了 | 専用スレッド。リージョンタスクはピン留め。単体テストで確認 |
| Region所有権とメールボックス | 完了 | 単体テストで確認。バニラTickの置換はしていない |
| 工業グラフ | 完了 | テスト用ノードと実行経路。MODアダプターは無し |
| 互換性サンドボックス | 完了 | 未知MODは LEGACY。単体テストで確認 |
| NeoForge設定 | 完了 | `run` の `config/weave-server.toml` が既定値で生成された |
| コマンド | テスト中 | 登録コードはある。ゲーム内での実行は未実施 |
| Profiler | 完了 | `ServerTickEvent` の前後。`/weave profile` の採取は未実施 |
| バニラTickの並列化 | 保留 | Mixinなし。設定を true にしても適用しない |
| 工業MODアダプター | 保留 | Create、Mekanism などは LEGACY |
| Forge 52.x | 保留 | 設計メモのみ |
| 単体テスト | 完了 | 27件成功、失敗0。時刻 2026-12-16T10:22:00Z |
| GameTest | 完了 | `runGameTestServer`。必須テスト1件が成功 |
| JMH | 完了 | 数値は `docs/benchmarks/results.md`。サーバー高速化の根拠ではない |
| Dedicated Server起動 | 完了 | `Done (5.379s)` と初期化ログ。確認後にプロセスを止めた |
| ストレステスト | 未実施 | `docs/development/stress.md` |
| サーバーベンチマーク | 未実施 | MSPTの数値はなし |
| GitHub Release | 実装中 | Releases 画面で `v*` タグを作るとテストとビルドを行い、その Release に JAR を追加する。実行は未実施 |

## 実行結果

単体テストは `WorkerPoolTest` 9件、`GraphSchedulerTest` 6件、`RegionSchedulerTest` 6件、`SandboxSafetyTest` 6件。失敗とエラーは0。

`:weave-neoforge:build` は成功した。成果物は `weave-neoforge/build/libs/weave-0.1.0.jar`。API、コア、サンドボックスのクラスを同梱している。

`:weave-neoforge:runServer` は開発用の専用サーバーを起動した。MODは Minecraft 1.21.1、NeoForge 21.1.268、Weave 0.1.0 だけである。ログは次のとおり。

- `Weaveの共通セットアップが完了しました`
- `Done (5.379s)! For help, type "help"`
- `Weaveを初期化しました。workerCount=6 regionEnabled=false graphEnabled=false`

初回の `server.properties` 不在は、ファイルを作る前のバニラの記録で、サーバーはそのまま起動した。確認後にプロセスを止めたため、Gradleの終了コードは1になった。起動失敗ではない。

`:weave-neoforge:runGameTestServer` は `All 1 required tests passed` のあと `Weaveのワーカーを停止しました` を出し、Gradleは成功した。テンプレートは `weave:empty`。テストは `entityTickAdvancesWhileParallelFlagsOff`。

## ブロッカー

バニラTickの並列化は保留のままである。21.1.268 のパッチ済みソースで `ServerLevel.tick` と `ServerChunkCache.tick` の順序は確認し、`docs/architecture/tick.md` に書いた。エンティティは乗物関係を見ながらメインスレッドで走査し、チャンクのアンロードは同じチャンクソースのTickにある。Lithiumの注入位置は突き合わせていない。この状態でMixinは入れない。
