# 🎙️ mic-select-voice-memo

録音に使うマイクを毎回選べる，Android 用のボイスメモアプリである．
録音は端末内の `Recordings/VoiceMemo/` に m4a 形式で保存する．
インターネット権限を持たず，データを外部へ送らない．
APK は [Releases](https://github.com/tomio2480/mic-select-voice-memo/releases/latest) で配布する．

## 📑 目次

- [✨ できること](#-できること)
- [📲 インストール](#-インストール)
- [🎛️ 使い方](#️-使い方)
- [🔐 権限](#-権限)
- [🔒 プライバシーとセキュリティ](#-プライバシーとセキュリティ)
- [🛠️ ビルド](#️-ビルド)
- [🚀 リリース手順](#-リリース手順)
- [⚠️ 制約と未検証の点](#️-制約と未検証の点)
- [📄 ライセンス](#-ライセンス)

## ✨ できること

- 接続中のマイクを一覧から選んで録音する．
- 選んだマイクを記憶し，次回の起動時に選び直す．
- 録音中は「実際の入力」と入力レベルを表示する．
- 画面を消しても録音を続ける（通知から停止できる）．
- 一覧から再生，名前の変更，共有，削除ができる．
- 再生中は画面下のシークバーで再生位置を動かせる．一時停止と再開もできる．

ヘッドセットを挿したまま本体マイクで録る使い方を想定している．
前回のマイクが外れている場合は，自動選択で録音して知らせる．

## 📲 インストール

1. Releases から最新の `VoiceMemo-x.y.z.apk` をダウンロードする．
2. ダウンロードした APK を開く．
3. 「提供元不明のアプリ」の許可を求められたら許可する．
4. 初回の録音時に，マイクと通知の権限を許可する．

Android 12 以上が必要である．
同じ署名鍵の APK なら，録音を残したまま上書き更新できる．

## 🎛️ 使い方

<!-- 図表キャプションは体言止めとするため，キャプション行のみ許容する． -->
<!-- textlint-disable ja-technical-writing/ja-no-mixed-period -->

表 1：画面の操作と動作

<!-- textlint-enable ja-technical-writing/ja-no-mixed-period -->

| 操作 | 動作 |
|---|---|
| マイクを選ぶ | 次回以降も同じマイクを使う |
| 録音開始 / 録音停止 | 録音の開始と停止 |
| 一覧をタップ | 再生と停止を切り替える |
| シークバーを動かす | 再生位置を移動する |
| 一時停止 / 再開 | 再生を一時停止し，同じ位置から再開する |
| 一覧を長押し | 名前の変更，共有，削除 |

録音中はマイクを切り替えられない．
名前に `/ \ : * ? " < > |` は使えない．PC へ移したときに扱えないためである．
同じ名前が既にある場合，Android が「名前 (1).m4a」のように番号を付ける．

## 🔐 権限

<!-- textlint-disable ja-technical-writing/ja-no-mixed-period -->

表 2：アプリが要求する権限

<!-- textlint-enable ja-technical-writing/ja-no-mixed-period -->

| 権限 | 用途 |
|---|---|
| RECORD_AUDIO | 録音 |
| FOREGROUND_SERVICE / FOREGROUND_SERVICE_MICROPHONE | 画面オフ中の録音継続 |
| POST_NOTIFICATIONS | 録音中の通知（拒否しても録音はできる） |
| MODIFY_AUDIO_SETTINGS | Bluetooth マイクへの経路切り替え |

## 🔒 プライバシーとセキュリティ

- インターネット権限を持たない．録音が端末の外へ出るのは，自分で共有したときだけである．
- 録音は共有フォルダの `Recordings/VoiceMemo/` に置く．
  PC への転送を簡単にするためである．
  そのため，音声ファイルへのアクセスを許可したほかのアプリからも読める．
- 録音中は通知とマイク使用中の表示が出る．
- Releases の APK は次の証明書で署名している．
  `apksigner verify --print-certs` の結果と照合できる．

```text
SHA-256: dc4d87c1f95a361c81be3f17789458ec6bd1528429b724291457adc48c5d1a6d
```

開発時のセキュリティレビューの決まりは [SECURITY.md](SECURITY.md) にまとめている．
脆弱性は公開 Issue ではなく，
[非公開の報告窓口](https://github.com/tomio2480/mic-select-voice-memo/security/advisories/new) から知らせてほしい．

## 🛠️ ビルド

JDK 17 以上と Android SDK（API 36）を用意して次を実行する．

```sh
./gradlew spotlessCheck       # ktlint による書式検査
./gradlew spotlessApply       # ktlint による自動整形
./gradlew testDebugUnitTest   # 単体テスト
./gradlew lintDebug           # Android lint
./gradlew assembleDebug       # デバッグ版 APK
```

署名済みの release 版には，`keystore.properties` が必要である．
`keystore.properties.example` をコピーし，鍵ファイルの場所とパスワードを書く．
両ファイルは `.gitignore` 済みである．リポジトリに置かないこと．

```sh
./gradlew assembleRelease     # app/build/outputs/apk/release/
```

CI では Gradle Wrapper の検証，ktlint，単体テスト，lint，CodeQL，zizmor を実行する．

## 🚀 リリース手順

1. `app/build.gradle.kts` の `versionCode` と `versionName` を上げる．
2. リリースノートを `docs/releases/v<versionName>.md` に書く．
3. PR をマージしたあと，次のどちらかで `release.yml` を動かす．
   - Actions → Release →「Run workflow」を main で実行する．
   - `v<versionName>` のタグを push する．

`release.yml` は署名済み APK と `.sha256` を Releases に公開する．
手動実行では，main の最新コミットに `v<versionName>` のタグを作る．
事前に，Actions の Secrets へ次の 2 つを登録しておく．

- `RELEASE_KEYSTORE_BASE64`：鍵ファイルを base64 にした文字列
- `RELEASE_KEYSTORE_PASSWORD`：鍵ファイルと鍵のパスワード

## ⚠️ 制約と未検証の点

- 実機で録音と再生が動くことは確認済みである（v1.0.0）．
  v1.1.0 以降に追加したシークバー，名前変更，一時停止は，実機では未確認である．
- Bluetooth マイクは通話用の経路で拾うため，音質は 8〜16 kHz 相当になる．
- 機種によっては，指定したマイクを Android が無視する場合がある．
  録音中の「実際の入力」表示で確認できる．
- アプリを削除して入れ直すと，以前の録音は一覧に出なくなる．
  ファイル自体は `Recordings/VoiceMemo/` に残る．

## 📄 ライセンス

[MIT License](LICENSE)
