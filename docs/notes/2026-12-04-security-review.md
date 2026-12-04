# v1.1.0 公開前のセキュリティレビュー

## 背景

- 公開リポジトリとして GitHub に置き，Releases で APK を配布する．
- 公開前に，アプリと配布物の両面を確認した．

## 判断

<!-- textlint-disable ja-technical-writing/ja-no-mixed-period -->

表 1：確認項目と結果

<!-- textlint-enable ja-technical-writing/ja-no-mixed-period -->

| 観点 | 結果 | 対応 |
|---|---|---|
| 外部公開コンポーネント | ランチャーの Activity のみ公開．録音サービスは非公開 | 対応不要 |
| 権限 | 録音・通知・FGS・音声設定のみ．INTERNET なし | 対応不要 |
| PendingIntent | 明示的 Intent と FLAG_IMMUTABLE | 対応不要 |
| 共有 | 対象 1 件に読み取り権限だけを一時付与 | 対応不要 |
| 名前変更の入力 | 区切り文字・制御文字・長さを検証 | 対応不要 |
| ログ出力 | Log 出力なし | 対応不要 |
| バックアップ | マイク選択の設定のみ対象 | 対応不要 |
| 保存先 | 共有フォルダのため，許可を得た他アプリから読める | 仕様として受容．README に明記 |
| 秘密情報 | 署名鍵とパスワードは .gitignore 済み | `*.keystore` も追加 |
| Gradle 配布物 | ハッシュ検証なし | `distributionSha256Sum` を追加 |
| APK 署名 | v2 のみ | 鍵ローテーションに備え v3 を有効化 |
| CI の Actions | 未導入 | full commit SHA でピンして導入 |

## 代替案と棄却理由

- CI での署名ビルド：鍵を GitHub Secrets に置く必要があるため，当初は見送った．
  その後，リリースの自動化のために採用した．対策は release-automation のメモに記す．
- R8 による難読化：公開ソースのため秘匿の効果がない．
  リフレクションを使わず縮小の利点も小さいため採らなかった．

## 参照

- [Android: Security checklist](https://developer.android.com/privacy-and-security/security-tips)
- [Gradle: Verifying the integrity of the Gradle Wrapper](https://docs.gradle.org/current/userguide/gradle_wrapper.html#sec:verification)
