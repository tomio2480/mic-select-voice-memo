# apksigner の出力形式が build-tools 37 で変わった

## 背景

- 初回のリリース実行で，署名証明書の検証が失敗した．
- APK 自体は正しい鍵で署名されていた．

## 判断

- 原因は `apksigner verify --print-certs` の出力形式の違いである．
  - build-tools 36 まで：`Signer #1 certificate SHA-256 digest: ...`
  - build-tools 37 から：`V3.0 Signer: certificate SHA-256 digest: ...`
- ランナーの最新版（37）を使ったため，旧形式前提の抽出が空になった．
- 検証を `scripts/check-signer.sh` に切り出し，形式によらず SHA-256 を抽出する．
- 署名者が複数いる場合は，すべての証明書が期待値と一致するときだけ通す．
- 両形式を含むテスト `scripts/check-signer.test.sh` を CI で実行する．

## 代替案と棄却理由

- build-tools の版を固定する：ランナーの更新で版が消えると壊れる．
  出力形式に依存しない方が保守しやすいため採らなかった．

## 参照

- [Android: apksigner](https://developer.android.com/tools/apksigner)
