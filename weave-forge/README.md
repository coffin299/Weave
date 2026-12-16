# Forge 52.x

このモジュールは将来のForge対応用である。現時点では実装を置かない。

NeoForge 21.1 のクラスをここへ移して共通化しない。Forge側が必要になったとき、`weave-api` と `weave-core` と `weave-sandbox` を依存関係にし、ローダー固有のイベントとMixinだけをこのモジュールに書く。

NeoForge版の動作を、このモジュールのために変えない。
