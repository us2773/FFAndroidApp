# Android app

## API connection

Set `api.baseUrl` in the Git-ignored `local.properties` on each development machine. Use the server's HTTP(S) base URL without an endpoint path. Do not commit the address or a generated APK to GitHub. The configured address is embedded in the APK.

The debug build permits HTTP for the lab server; release builds require HTTPS. `SampleAnalysisApi().analyze(delaySeconds)` calls the sample API on an IO dispatcher, accepts a delay from 0 to 300 seconds, and returns a typed result or an HTTP, network, or response parsing error. It does not connect to a screen. The server must run in real mode with the sample measurement prepared.

## 撮影機能の実機確認

debugビルドをインストールし、ランチャーの「撮影テスト」を開く。撮影開始を押し、カメラ権限を許可する。前面カメラで10秒間、音声なしで撮影し、アプリ内部の `files/videos` に保存する。映像のプレビューは表示しない。

保存完了後、動画をタップして再生操作を表示し、長さと顔の映りを確認する。「動画を削除」で表示中の動画を削除できる。動画を削除してから次の撮影を開始する。画面を開き直すと保存済みの最新動画を表示する。権限を拒否した場合の案内や、撮影中に画面を離れた場合の中断も確認する。中断時の動画は削除する。エミュレータではカメラ入力を使わず、画面や権限、ログを確認する。

## ユーザ登録・取得の確認

接続先がテスト用サーバであることを確認してから、debugビルドの「ユーザ登録テスト」を開く。「一覧を取得」で登録済みユーザを確認し、「ユーザを登録」のダイアログから名前を送信する。同じ名前を再度入力すると登録せず案内を表示する。登録は接続先サーバのDBを書き換える。サーバのデータディレクトリとポートを普段の環境から分離して確認する。

debugビルドでは `-PtestApiBaseUrl=http://127.0.0.1:18765` のように一時的な接続先を指定できる。エミュレータとPC上のテストサーバを接続する場合は、対象エミュレータに対して `adb reverse tcp:18765 tcp:18765` を設定する。端末に入れるAPKの接続先を必ず確認する。

## ユーザ選択の確認

debugビルドの「ユーザ選択テスト」で一覧から利用者を選び、選択された名前とユーザIDを確認する。別の利用者への切り替え、画面回転後の維持、画面終了・アプリ再起動後の未選択を確認する。取得に失敗した場合や一覧が空の場合も確認する。選択は永続保存しない。

## 動画管理の内部機能

`VideoManager` は、ユーザIDと撮影日時を指定して録画先を予約し、完了後に動画とDBの記録を結び付ける。取得と削除はユーザIDと動画IDを指定する。中断した録画や見つからない動画は `recover` の結果で確認でき、途中だった削除は再試行する。既存の撮影テスト画面とはまだ接続されておらず、既存の動画は自動登録・削除しない。各操作はメインスレッド以外で実行する。
