# 導入先パックとの互換性

対象ディレクトリは `C:\Users\coffi\AppData\Roaming\.minecraft\mods`。263個のJarがあり、ランチャーには NeoForge 21.1.268 がある。Weaveのビルド基準も 21.1.268 である。

この文書は検出方針であり、各MODの内部Tickを読んだ結果ではない。すべて `LEGACY` としてメインスレッドに残す。

## 工業系で台帳に理由を付けるもの

| MOD ID | パック内の例 | 扱い |
| --- | --- | --- |
| `create` | create-1.21.1-6.0.10.jar と多数のアドオン | LEGACY。機械Tickは未調査 |
| `mekanism` | Mekanism-1.21.1-10.7.19.85.jar と追加モジュール | LEGACY |
| `industrialforegoing` | industrialforegoing-1.21-3.6.40.jar | LEGACY |
| `enderio` | enderio-8.2.14-beta.jar | LEGACY |
| `pipez` | pipez-neoforge-1.21.1-1.2.31.jar | LEGACY |
| `storagedrawers` | StorageDrawers-neoforge-1.21.1-13.11.4.jar | LEGACY |
| `sophisticatedbackpacks` | sophisticatedbackpacks-1.21.1-3.26.3.2158.jar | LEGACY |
| `sophisticatedcore` | sophisticatedcore-1.21.1-1.5.1.2341.jar | LEGACY |

Createのアドオンは個別IDのまま未知MODとして `LEGACY` になる。専用理由は付けない。

## このパックに無かった候補

Applied Energistics 2、Thermal Series、Immersive Engineering は、指示書の将来候補だが、この mods フォルダには無かった。アダプターも調査メモも作っていない。

## 共存させる最適化

Lithium、ModernFix、FerriteCore、ScalableLux、smoothchunk、Spark が入っている。Weaveはこれらを無効化しない。`ServerLevel` へのMixinは入れていないので、Lithiumの変換と既定状態では重ならない。

## クライアントMOD

Sodium、Iris などはクライアント側である。Weaveの処理は論理サーバーの開始後だけ動く。クライアントの描画は対象外である。
