# Tick処理の調査

調査対象は Minecraft 1.21.1 に NeoForge 21.1.268 のパッチを当てたソースである。実体は Gradle キャッシュの `sourcesAndCompiledWithNeoForge` にある `ServerLevel.java`、`MinecraftServer.java`、`ServerChunkCache.java` を読んだ。未確認の注入はMixinにしていない。

## NeoForge 1.21.1 で確認したフック

`net.neoforged.neoforge.event.EventHooks` のJavadocより。

| イベント | 発火位置 |
| --- | --- |
| `ServerTickEvent.Pre` | `MinecraftServer.tickServer(BooleanSupplier)` の先頭 |
| `ServerTickEvent.Post` | `MinecraftServer.tickServer(BooleanSupplier)` の末尾 |
| `LevelTickEvent.Pre` | `Minecraft.tick()` と `MinecraftServer.tickChildren(BooleanSupplier)` で、レベルTickの try に入る直前 |
| `LevelTickEvent.Post` | 同じ try を出た直後 |
| `EntityTickEvent.Pre` | `LivingEntity.tick()` の先頭。キャンセルできる |
| `EntityTickEvent.Post` | `LivingEntity.tick()` の末尾。Preをキャンセルすると発火しない |

`EntityTickEvent` は全エンティティではなく、`LivingEntity.tick()` に紐づく。これを全エンティティの並列化点としては使わない。

`ServerTickEvent` は論理サーバーでのみ発火する。Weaveの計測と、フラグがオンのときの登録処理はここへ接続する。

## `MinecraftServer.tickServer` の順序

21.1.268 のパッチ済みソースでは、次の順である。

1. `EventHooks.fireServerTickPre`
2. `tickRateManager.tick`
3. `tickChildren`
4. ステータス更新、オートセーブ（`saveEverything`）
5. Tick時間の集計
6. `EventHooks.fireServerTickPost`

Weaveの計測と、フラグがオンのときの登録処理は 1 の中で動く。セーブより前である。フラグがオフのときは、ここでワールドを変更しない。

`tickChildren` は各 `ServerLevel` について `fireLevelTickPre`、`serverlevel.tick`、`fireLevelTickPost` の順で呼ぶ。その後に接続、プレイヤー、チャンク送信が続く。

## `ServerLevel.tick` の順序

`tick(BooleanSupplier)` の本文は次の順である。

1. ワールドボーダー、天候、睡眠、`tickTime`
2. `blockTicks.tick` のあと `fluidTicks.tick`。スケジュールされたブロックと液体
3. レイド
4. `getChunkSource().tick`
5. `runBlockEvents`
6. `entityTickList` を走査し、乗物に乗っていないエンティティだけ `guardEntityTick` する
7. `tickBlockEntities`
8. `entityManager.tick`

エンティティの走査はメインスレッド上のリストであり、乗物と乗客の関係を見ている。ブロックエンティティはその後である。この順を崩すMixinは入れていない。

## `ServerChunkCache.tick` の順序

`tick(BooleanSupplier, boolean)` は、距離マネージャの更新のあと、第二引数が true のとき `tickChunks` と `chunkMap.tick` を呼ぶ。続けてアンロード側の `chunkMap.tick(BooleanSupplier)` を呼ぶ。

`tickChunks` の中で `NaturalSpawner.createState` と `NaturalSpawner.spawnForChunk` が走り、ブロックをTickしてよいチャンクでは `ServerLevel.tickChunk(LevelChunk, int)` がランダムTick速度付きで呼ばれる。チャンクのアンロードと同じメソッド群にあるため、ここはワーカーへ分けない。

## この版の接続

接続したのは `ServerTickEvent.Pre/Post`、`ServerStartingEvent`、`ServerStoppingEvent`、`RegisterCommandsEvent` だけである。

`parallel_entities` などの設定は読めるが、上記の順序を入れ替えないので適用しない。ログに警告を出す。

## 停止

致命的不整合で `strict_validation` が true のとき、サーバースレッドから `MinecraftServer.halt(false)` を呼ぶ。待ちにしないのは、サーバースレッド自身が停止完了を待つと止まらなくなるためである。このメソッド名は 21.1.268 向けのコンパイルで確認した。
