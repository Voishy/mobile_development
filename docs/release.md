# Releases

A tag `v*` runs `.github/workflows/release.yml`. It tests, builds both APKs, signs them, checks them and makes a **draft** pre-release with SHA-256 sums. A person reads the draft and publishes it.

## The signing key (once)

Android installs an update only if it is signed with the same key. **If the key or its password is lost, nobody can update the app.** Keep a copy of both outside the laptop, and never add the key to the repository.

Make the key. `keytool` asks for a password:

```powershell
keytool -genkeypair -keystore "$HOME\voishy.jks" -alias voishy -keyalg RSA -keysize 4096 -validity 10000
```

Add four secrets to the repository. Each command after the first asks for the value:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\voishy.jks")) | gh secret set VOISHY_KEYSTORE_BASE64 --repo Voishy/mobile_development
```

```powershell
gh secret set VOISHY_KEYSTORE_PASSWORD --repo Voishy/mobile_development
```

```powershell
gh secret set VOISHY_KEY --repo Voishy/mobile_development
```

```powershell
gh secret set VOISHY_KEY_PASSWORD --repo Voishy/mobile_development
```

`VOISHY_KEY` is the alias, `voishy`. The key password is the same as the password of the keystore.

## A release

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, and merge.
2. Tag the commit on `master` and push the tag, for example `v2.0.0-beta1`.
3. Read the draft on GitHub and publish it.

## A signed build on the laptop

Set `VOISHY_KEYSTORE` to the path of the key file, and the three other values as above, then run `./gradlew assembleOfflineRelease assembleOnlineRelease`. Without all four values the builds are not signed.
