# タグの push による署名リリースの自動化

## 背景

- APK を GitHub Releases に紐付けて管理したい．
- 手元で署名した APK を毎回手作業で添付するのは手間がかかる．

## 判断

- `v*` タグの push で `release.yml` が動き，署名済み APK を公開する．
- Actions 画面の「Run workflow」からも起動できるようにした．
  作業に使う Claude のセッションはタグを push できない．スマホから操作したい事情もある．
  手動実行は main に限り，既存のタグとは重複させない．
- 署名鍵は base64 にして Secrets の `RELEASE_KEYSTORE_BASE64` に置く．
  パスワードは `RELEASE_KEYSTORE_PASSWORD` に置く．
- 漏えいと取り違えを防ぐため，次の対策を入れた．
  - Secrets を参照するのは，タグで起動する `release.yml` だけにする．
  - Dependabot とフォークからの PR の実行には Secrets が渡らない．
  - Actions は full commit SHA でピンし，ジョブ権限は `contents: write` に限る．
  - 他のワークフローが書いた Gradle キャッシュを使わない．
  - 復元した鍵ファイルはビルド直後に削除する．
  - 署名証明書の SHA-256 が既知の値と違えば公開しない．
  - タグと `versionName` の不一致，リリースノートの欠落でも公開しない．

## 代替案と棄却理由

- 手元で署名して手動で添付する：鍵を手元だけで管理できる．
  一方で毎回の手作業が残る．利用者が自動化を選んだため採らなかった．
- Environment の承認付きで Secrets を使う：防御は強いが設定が増える．
  単独運用のため，まずはタグ起動に限る方式とした．必要になれば移行する．

## 参照

- [GitHub Docs: Using secrets in GitHub Actions](https://docs.github.com/actions/security-for-github-actions/security-guides/using-secrets-in-github-actions)
- [GitHub Docs: Security hardening for GitHub Actions](https://docs.github.com/actions/security-for-github-actions/security-guides/security-hardening-for-github-actions)
