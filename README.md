# AnimScaleTuner

Androidのアニメーション倍率3種（ウィンドウ、画面遷移、アニメーター）を、
開発者向けオプションの選択肢より細かく、0.00〜1.00倍まで0.01刻みの
スライダーで設定する小さなアプリ。

## 権限

書き込みには `WRITE_SECURE_SETTINGS` 権限が必要で、通常の許可
ダイアログでは付与できない。インストール後に一度だけadbで付与する。
rootは不要。

```sh
adb shell pm grant jp.masamasa1029.animscaletuner \
    android.permission.WRITE_SECURE_SETTINGS
```

アプリを更新しても権限は残るが、アンインストールして入れ直すと
消えるため、再付与が必要。

## ビルド

依存ライブラリなしのJava単一画面アプリ。Gradleを使わず、
Android SDKツールだけでAPKを作る `build-manual.sh` を使う。
署名鍵は環境変数 `SIGNING_KEYSTORE` と `SIGNING_KEYSTORE_PASSWORD_FILE`
で渡す。

GitHub Actionsでもビルドできる。Actionsタブ →「Build」→
「Run workflow」で、署名済みAPKがReleasesへ添付される
(署名鍵はリポジトリのSecretsから復元する)。
