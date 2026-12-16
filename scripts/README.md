# スクリプト

`WriteEmptyStructure.java` は、GameTest用の `empty.nbt` を再生成する。通常のビルドでは実行しない。生成済みの構造は `weave-neoforge/src/main/resources/data/weave/structure/empty.nbt` にある。

```powershell
javac -encoding UTF-8 scripts\WriteEmptyStructure.java -d scripts\build
java -cp scripts\build WriteEmptyStructure weave-neoforge\src\main\resources\data\weave\structure\empty.nbt
```

テストとサーバー起動はリポジトリ直下で行う。

```powershell
.\gradlew.bat :weave-tests:test
.\gradlew.bat :weave-neoforge:runServer
.\gradlew.bat :weave-benchmarks:jmh
```

ビルドしたJarを `.minecraft\mods` へは自動でコピーしない。
