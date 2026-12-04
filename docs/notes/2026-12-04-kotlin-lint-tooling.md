# Kotlin の書式検査に ktlint を採用する

## 背景

- Kotlin の formatter と静的解析が未導入だった（Issue #8）．
- 静的解析は Android lint と CodeQL で一部を担っている．

## 判断

- ktlint 1.8.0 を Spotless 8.12.0 経由で導入する．
  - `./gradlew spotlessCheck` を CI で実行し，書式の崩れを検出する．
  - 書式は `android_studio` とした．1 行 100 文字の Android の慣例に合う．
  - `ktlint_official` と比べて既存コードの変更量も少なかった（約 190 行と約 550 行）．
- `@Test` の付いた関数は命名規則の対象外にする．テスト名は日本語で振る舞いを書くためである．
- 自動整形で読みにくくなった箇所は，変数に切り出すなどして書き直した．

## 代替案と棄却理由

- detekt：最新の安定版 1.23.8 は Kotlin 2.0.21 向けに作られている．
  Kotlin 2.4 に対応した 2.0 系はアルファ版のため，安定版の公開を待つ．
- jlleitschuh の ktlint プラグイン：Spotless は更新が活発で，Gradle 9 での利用例も多い．

## 注意点

- ktlint の版は `build.gradle.kts` の文字列で指定しており，Dependabot は追随しない．
  Spotless の更新に合わせて手動で見直す．

## 参照

- [ktlint](https://pinterest.github.io/ktlint/)
- [Spotless Gradle plugin](https://github.com/diffplug/spotless/tree/main/plugin-gradle)
- [detekt: Compatibility](https://detekt.dev/docs/introduction/compatibility)
