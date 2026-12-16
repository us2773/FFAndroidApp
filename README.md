# Android app

## API connection

Set `api.baseUrl` in the Git-ignored `local.properties` on each development machine. Use the server's HTTP(S) base URL without an endpoint path. Do not commit the address or a generated APK to GitHub. The configured address is embedded in the APK.

The debug build permits HTTP for the lab server; release builds require HTTPS. `SampleAnalysisApi().analyze(delaySeconds)` calls the sample API on an IO dispatcher, accepts a delay from 0 to 300 seconds, and returns a typed result or an HTTP, network, or response parsing error. It does not connect to a screen. The server must run in real mode with the sample measurement prepared.

## 撮影機能の実機確認

debugビルドでランチャーの「撮影テスト」を開き、一覧からユーザを選択する。撮影開始を押し、カメラ権限を許可する。前面カメラで10秒間、音声なしで撮影し、アプリ内部の `files/managed-videos` に保存する。動画ID・ユーザID・撮影日時は端末内 `videos.db` に記録する。映像のプレビューは表示しない。

保存完了後、「動画を再生」で長さと顔の映りを確認する。再生中の戻る操作または「動画を閉じる」で再生を終了する。「動画を削除」で表示中の動画とDBの記録を削除できる。保存済み動画を残したまま次を撮影でき、画面には選択したユーザの最新動画を表示する。撮影が中断された場合は未完了の記録と途中の動画を自動削除せず、次回の画面起動時に未完了件数を表示する。旧 `files/videos` の動画は自動移行・削除しない。

## ユーザ登録・取得の確認

接続先がテスト用サーバであることを確認してから、debugビルドの「ユーザ登録テスト」を開く。「一覧を取得」で登録済みユーザを確認し、「ユーザを登録」のダイアログから名前を送信する。同じ名前を再度入力すると登録せず案内を表示する。登録は接続先サーバのDBを書き換える。サーバのデータディレクトリとポートを普段の環境から分離して確認する。

debugビルドでは `-PtestApiBaseUrl=http://127.0.0.1:18765` のように一時的な接続先を指定できる。エミュレータとPC上のテストサーバを接続する場合は、対象エミュレータに対して `adb reverse tcp:18765 tcp:18765` を設定する。端末に入れるAPKの接続先を必ず確認する。

## ユーザ選択の確認

debugビルドの「ユーザ選択テスト」で一覧から利用者を選び、選択された名前とユーザIDを確認する。別の利用者への切り替え、画面回転後の維持、画面終了・アプリ再起動後の未選択を確認する。取得に失敗した場合や一覧が空の場合も確認する。選択は永続保存しない。

## 動画管理の内部機能

`VideoManager` は、ユーザIDと撮影日時を指定して録画先を予約し、完了後に動画とDBの記録を結び付ける。取得と削除はユーザIDと動画IDを指定する。中断した録画や見つからない動画は `recover` の結果で確認でき、途中だった削除は再試行する。撮影テスト画面から管理窓口を利用する。既存の管理外動画は自動登録・削除しない。各操作はメインスレッド以外で実行する。

## 測定機能の確認

撮影テスト画面でユーザを選択して撮影すると、保存完了後にその動画とユーザID、撮影日時を `POST /v2/analyses` に送信する。日本時間の時差付き日時を送り、サーバはUTCへ正規化する。HTTPコードと分析statusをToastに表示する。通信が切れた場合でもサーバ側で処理が完了している可能性があるため、再撮影する前に履歴を確認する。端末内の動画は自動削除しない。

検証には普段のDBと分離したサーバを使う。サンプル分析モードでも送信先は実際の `/v2/analyses` だが、返る特徴量は合成値で、実分析ではない。実分析の確認には別途、分離した実分析環境が必要。サンプル応答専用の `/v2/sample-analyses` は使用しない。
