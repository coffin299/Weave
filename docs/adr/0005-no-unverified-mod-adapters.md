# ADR-0005 工業MODの内部Tickはアダプターにしない

## 状態

採用

## 背景

Create、Mekanism、Industrial Foregoing、Ender IO、Pipez などは導入先にある。内部のTickを未調査のまま別スレッドへ渡すと、液体、エネルギー、アイテムの重複や消失が起きる。

## 決定

- `IndustrialNode`、スナップショット、結果、DAG、コミット検証までは実装する。
- 具体的なMODの機械クラスをWeaveから呼ばない。
- 起動時に検出したMODは `LEGACY` として台帳へ記録する。
- 上記の工業MODには、未調査である理由を残す。
- AE2、Thermal、Immersive Engineering はこのパックに無いので、対応対象に数えない。

## 結果

グラフの正しさはテスト用ノードで検証できる。実機の並列化は、計算と反映を分離できると確認した処理だけが後から登録される。
