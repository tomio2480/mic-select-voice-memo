# 初期設計の判断

## 背景

- ヘッドセットと本体マイクを使い分けて録音したい．
- 既存アプリの多くは入力マイクを選べず，Android の自動切り替えに従う．
- 録音を PC へ移して使う前提がある．

## 判断

- AndroidX などの外部ライブラリを使わず，標準 API だけで作る．
  依存を減らし，供給網のリスクと更新の手間を小さくする．
- `AudioManager.getDevices` で入力機器を列挙する．
  `MediaRecorder.setPreferredDevice` で録音に使うマイクを指定する．
- Bluetooth マイクは `setCommunicationDevice` で通話用の経路を開く．
  開かないと音が届かないためである．
- 選んだマイクは「種類＋アドレス」で保存する．
  機器の id は接続し直すと変わるためである．
- 録音はフォアグラウンドサービス（種類 microphone）で行う．
  画面オフ中もマイクの入力を受け取るためである．
- 保存先は MediaStore の `Recordings/VoiceMemo/` とする．
  書き込み中は `IS_PENDING` を立て，未完成のファイルを他アプリから隠す．
- minSdk は 31（Android 12）とする．
  `setCommunicationDevice` と `DIRECTORY_RECORDINGS` を分岐なしで使える．
- 名前変更では `/ \ : * ? " < > |` と制御文字を拒否する．
  拡張子込み 255 バイトを上限とする．PC へ移しても扱える名前に限るためである．

## 代替案と棄却理由

- アプリ専用領域への保存：他アプリから読めず安全だが，PC への転送に手間がかかる．
  利用目的に合わないため採らなかった．
- `AudioRecord` と `MediaCodec` による録音：細かい制御はできるがコードが増える．
  `MediaRecorder` で要件を満たせるため採らなかった．
- minSdk 29 対応：API ごとの分岐が増える．対象端末で不要なため採らなかった．

## 参照

- [Android: AudioManager](https://developer.android.com/reference/android/media/AudioManager)
- [Android: Foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types)
