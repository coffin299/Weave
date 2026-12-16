# Weave

Minecraft 1.21.1 / NeoForge 21.1.x のサーバー処理を、ワールドデータを壊さない範囲で複数コアへ分散するためのMODです。

現在の版は `0.1.0` です。専用ワーカー、リージョン所有権、工業グラフ、互換性台帳、計測、診断コマンドまでが入っています。エンティティTick、ブロックエンティティTick、ランダムTick、スケジュールTick、Create や Mekanism などの機械処理は、未検証のため並列化しません。

## 安全方針

- 未知のMODは `LEGACY` としてメインスレッドのまま動かす。
- ワーカーへ渡すのは不変スナップショットだけにする。
- ワールドへの反映は所有権のあるスレッドで行う。
- 反映の途中で失敗した処理は再実行しない。厳密検証ではサーバーを停止できる。
- リージョンに属するタスクは、空いている別ワーカーへ奪わない。
- チャンクの保存、読み込み、アンロードは並列化しない。
- 性能の良し悪しは、計測するまで主張しない。

## 必要環境

- Java 21（ビルドは toolchain で取得する）
- Minecraft 1.21.1
- NeoForge 21.1.268 を基準にビルドしている。対応範囲は `21.1` 以上 `21.2` 未満
- 導入先の例: `C:\Users\coffi\AppData\Roaming\.minecraft\mods` には、このリポジトリから自動ではコピーしない

## ビルド

```powershell
.\gradlew.bat :weave-tests:test
.\gradlew.bat :weave-neoforge:build
.\gradlew.bat :weave-neoforge:runServer
.\gradlew.bat :weave-neoforge:runGameTestServer
.\gradlew.bat :weave-benchmarks:jmh
```

成果物は `weave-neoforge/build/libs/weave-0.1.0.jar` です。開発用サーバーは `weave-neoforge/run` に起動します。`runServer` は専用サーバーが動き続けるので、確認が終わったら止めてください。

## リリース

Actions の「リリース」ワークフローに **Run workflow** が出ます。このファイルがデフォルトブランチに入っている必要があります。右上の `...` メニューではなく、ワークフロー画面の右側にあるボタンです。

1. **Actions** → **リリース** を開く
2. **Run workflow** を押す
3. **Use workflow from** で、ビルドするブランチを選ぶ
4. タグ欄に `v0.1.0` と入力して実行する

タグがまだ無いときは、選んだブランチの先頭コミットにそのタグを付けて Release を作ります。既にあるタグは、そのタグのコミットをビルドします。成功すると Release に `weave-<版>.jar` が載ります。タグ `v0.1.0` の版は `0.1.0` です。この実行中だけ `mod_version` をタグの版で上書きします。`v0.2.0-rc.1` のようにハイフンを含む版はプレリリースになります。

`v*` タグを push した場合も、同じビルドが走ります。ワークフローはリポジトリ内の Gradle Wrapper を使います。専用サーバーと GameTest はこの Release では動かしません。

## 確認

2026-12-16 の記録です。完成ではありません。詳細は [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) と [docs/benchmarks/results.md](docs/benchmarks/results.md) にあります。

- 単体テストは27件成功
- MODのビルドは成功
- 開発用の専用サーバーは `Done` まで起動し、`regionEnabled=false` と `graphEnabled=false` で初期化した
- GameTestは必須1件が成功
- JMHはコアのソートとキュー投入だけを測った。サーバーMSPTの改善とは別
- `/weave` コマンドのゲーム内実行と、ストレステストはまだ

## 設定

サーバー設定は `config/weave-server.toml` です。初回起動時に生成されます。

初期値では `general.enabled = true` ですが、`region.enabled` と `graph.enabled` は `false` です。`parallel_entities` などを `true` にしても、未検証のバニラTickは並列化しません。ログにその旨を出します。

| 節 | 役割 |
| --- | --- |
| `general` | 有効化、デバッグ、安全モード |
| `threading` | ワーカー数、ワークスティーリング、メインスレッド分の予約 |
| `region` | リージョンサイズとマージン。サイズは検討値 |
| `graph` | 登録済み工業ノードの並列計算 |
| `compatibility` | 未知MODは `LEGACY` |
| `profiling` | MSPTの周期サンプル |

`safe_mode` は、安全性違反のあと並列処理を続けないための方針です。機能フラグそのものは `region.enabled` と `graph.enabled` が切り替えます。

## コマンド

権限レベル2が必要です。

| コマンド | 内容 |
| --- | --- |
| `/weave status` | 版、ワーカー、リージョン、キュー、平均MSPT、フォールバック、違反 |
| `/weave report` | ゲームディレクトリへ `weave-report.txt` を書く |
| `/weave profile` | サンプル収集を開始する |
| `/weave profile stop` | サンプルの平均と最大を出す |
| `/weave threads` | ワーカーの状態 |
| `/weave regions` | 使用中のリージョン |
| `/weave compatibility` | 台帳の件数 |
| `/weave compatibility list` | MODごとのレベル |
| `/weave compatibility inspect <modid>` | 1件の理由 |
| `/weave graph` | ノード数と直近の実行結果 |
| `/weave debug` | 詳細ログの切り替え |

## モジュール

| モジュール | 役割 |
| --- | --- |
| `weave-api` | リージョン、グラフ、互換性の型 |
| `weave-core` | ワーカー、所有権、DAG。Minecraftに依存しない |
| `weave-sandbox` | 検証、フォールバック、台帳 |
| `weave-neoforge` | 設定、イベント、コマンド |
| `weave-forge` | Forge 52.x 用のメモだけ |
| `weave-tests` | JUnit |
| `weave-benchmarks` | JMH |

設計の詳細は [docs/architecture/overview.md](docs/architecture/overview.md)、進捗は [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) を見てください。
