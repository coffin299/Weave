# ADR-0001 モジュール境界

## 状態

採用

## 背景

ローダー固有のクラスがスケジューラへ混ざると、単体テストにMinecraftの起動が必要になり、Forge移植時に境界が消える。

## 決定

- `weave-api` は不変値とインターフェースだけを置く。
- `weave-core` はワーカー、リージョン、DAGを実装し、Minecraft、NeoForge、Forgeに依存しない。
- `weave-sandbox` は検証とフォールバックを担い、coreを使う。
- `weave-neoforge` だけがNeoForgeとMinecraftへ依存する。
- `weave-forge` はメモだけとし、NeoForgeの実装を共通化して持ち上げない。

## 結果

エンジンのテストはJUnitだけで回せる。ローダーの差はサーバー層に閉じる。
