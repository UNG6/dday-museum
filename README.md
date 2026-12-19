# dday-museum

나 혼자 쓰는 D-day 꾸미기 + 클립 박물관 안드로이드 앱 (이름은 나중에 정함).

## APK 받기

폰에서 [Releases 최신판](https://github.com/UNG6/dday-museum/releases/latest)을 열고 `.apk` 파일을 받아 설치한다.

## 만드는 방법

`main`에 코드를 올리면 GitHub Actions(`.github/workflows/build-apk.yml`)가 APK를 만들고 Releases에 올린다.
서명 키는 저장소 Secrets(`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`)에 둔다.
같은 키를 계속 써야 덮어 설치할 때 데이터가 남는다.
