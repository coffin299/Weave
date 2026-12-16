# ADR-0002 既定は並列オフ

## 状態

採用

## 背景

未検証の並列Tickを有効にすると、アイテムや液体の二重処理が起き得る。計測とワーカー起動はワールドを変えない。

## 決定

- `general.enabled` の初期値は true。エンジンと計測は起動する。
- `region.enabled` と `graph.enabled` の初期値は false。
- `parallel_entities`、`parallel_block_entities`、`parallel_random_ticks`、`parallel_scheduled_ticks` の初期値は false。trueでも未検証のバニラTickには適用しない。
- `unknown_mod_policy` の初期値は `LEGACY`。
- `safe_mode` と `strict_validation` の初期値は true。

## 結果

導入直後のサーバーは、バニラのTick順をWeaveが入れ替えない。並列経路は設定と、登録されたノードがあるときだけ動く。
