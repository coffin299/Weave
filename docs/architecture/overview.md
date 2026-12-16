# アーキテクチャ

Weaveは、Minecraftの可変ワールドをワーカーへ渡さない。渡してよいのは不変のスナップショットと、その計算結果だけである。

```text
サーバーTick開始
    ServerTickEvent.Pre
        計測開始
        region.enabled のとき、所有者スレッドでメールを取り出す
        graph.enabled のとき、登録ノードを波面実行する
    バニラのレベルTick（Weaveは置換しない）
    ServerTickEvent.Post
        計測終了
```

## モジュール境界

`weave-api` はインターフェースと不変値だけを持つ。`weave-core` がワーカー、リージョン、DAGを実装する。`weave-sandbox` が世代検証、再実行禁止、未知MODの `LEGACY` を担う。NeoForgeのクラスは `weave-neoforge` から出さない。

依存は `api ← core ← sandbox ← neoforge` の一方向である。

## ワーカー

固定スレッドで、`ForkJoinPool.commonPool()` は使わない。待機数が `queueCapacity`（内部値 8192）を超えると `BackpressureException` で受け付けを拒否する。実行開始前のキャンセルだけを保証する。

リージョンID付きのタスクは `hash(region) % workerCount` のスレッドに固定する。ワークスティーリングがオンでも、そのタスクは他のワーカーが取らない。リージョンを持たないタスクだけが共有キューに乗る。

## リージョン

検討値は一辺 8 チャンク、マージン 2 チャンクである。確定寸法ではない。負のチャンク座標は床除算で区切る。

状態は `MAIN_THREAD`、`WORKER_THREAD`、`TRANSFERRING` である。移動中は取得できない。アンロード中は新規取得を止める。メールボックスは宛先の所有者だけが取り出せる。取り出したメールをワールドへ自動適用はしない。

マージン内と、別リージョンへのアクセスはメインスレッドへ戻す。別リージョンは違反としても数える。

## 工業グラフ

`createSnapshot` と `commit` は呼び出し元スレッド、`compute` は並列時だけワーカーで行う。波面はトポロジカルソートの独立集合である。循環がある計画は実行しない。計算に失敗したノードの後続は隔離する。

コミット前に世代と指紋を見比べる。`commit` が例外を出した場合、そのノードは毒付きになり、同じ結果を再実行しない。

## 互換性

ロードされたMODは起動時に台帳へ入る。Create、Mekanism、Industrial Foregoing、Ender IO、Pipez、Storage Drawers、Sophisticated 系も理由付きの `LEGACY` である。アダプターはまだ無い。

`parallel_entities`、`parallel_block_entities`、`parallel_random_ticks`、`parallel_scheduled_ticks` は設定として読めるが、適用しない。
