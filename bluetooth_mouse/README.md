# Pocket Mouse

Android 9 以降のスマートフォンを Bluetooth Classic HID マウスとして使う試作アプリ。
接続先へ専用アプリをインストールする必要はありません。
インターネット・位置情報・アカウントを使用しません。

## ビルド

Android Studio でこのディレクトリを開きます。JDK 17、Android SDK Platform 35、
Android Gradle Plugin 8.7.3、Gradle 8.9 を使用します。
Gradle Sync 後に Build > Build APK(s) または gradle :app:assembleDebug を実行すると
app/build/outputs/apk/debug/app-debug.apk が生成されます。
Gradle Wrapper は同梱していません。Android Studio の Gradle 設定またはインストール済みの Gradle 8.9 を使用してください。
GitHub Actions の Pocket Mouse APK ワークフローから自動生成できます。
成功後に pocket-mouse-debug アーティファクトから APK を取得できます。

## 接続

1. スマホでアプリを開き、有効にするを押します。
2. Android 12 以降の場合、付近のデバイスの権限を許可します。
3. ペアリングを押し、端末を検出可能にします。
4. Windows / Android タブレット等の Bluetooth 設定でスマホ（または Pocket Mouse）を選択し、ペアリングを承認します。
5. 自動接続しない場合は、アプリの接続先を選択からペアリング済み機器を選びます。
6. 接続済みの表示を確認して操作します。

## 操作

- 1 本指でカーソル移動、1 本指タップで左クリック
- 2 本指で上下スクロール、2 本指タップで右クリック
- 長押し後に指を動かすと左ドラッグ
- 左右クリックボタンは押している間は押下状態を送信
- スライダーで感度を変更
- 切断ボタンで接続解除

## 制約・検証

BluetoothHidDevice API (API 28+) を利用します。機種やOS側でHID Deviceプロファイルが
無効になっている場合は利用できません。アプリは前面動作を前提とし、
バックグラウンドではOSがHID登録を解除する可能性があります。
Bluetooth接続、Androidビルド、実機での操作は未検証です。
HIDレポートの符号付値のエンコードについてはJava 21ソース実行で単体テスト済みです。
Boot protocol時はスクロールを送信しません。
システムのペアリング画面を閉じてアプリに戻ってください。
既にスマホと接続先が別のBluetoothプロファイルでペアリング済みなら、
相手側で一度登録を削除して再ペアリングすると改善することがあります。

## 参考

- https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice
- https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
