# ADR-0003 Tickはイベントを優先し、未確認のMixinは入れない

## 状態

採用

## 背景

導入先にはLithiumがあり、`ServerLevel` 付近のMixinと衝突し得る。NeoForge 1.21.1 は `ServerTickEvent` を `MinecraftServer.tickServer` の前後で発火する。エンティティ全体のTick点は、`EntityTickEvent` が `LivingEntity.tick` に限定されるため、これだけでは足りない。

## 決定

- 計測、起動、停止、コマンドはNeoForgeイベントに接続する。
- `ServerLevel` 以下へのMixinは、メソッド本文と他MODの注入位置を確認するまで追加しない。本文の順序は 2026-12-16 に 21.1.268 のパッチ済みソースで確認した。Lithiumの注入位置は未確認のままなので、Mixinは追加しない。
- 確認できないシグネチャは注入しない。
- バニラのエンティティ、ブロックエンティティ、ランダムTick、スケジュールTickはメインスレッドのままにする。

## 結果

既定設定ではLithiumのMixinとWeaveのMixinが重ならない。並列Tickは未完了として状態ファイルに残す。
