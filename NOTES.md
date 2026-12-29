# 초간단독서기록 v1.0.1 (광고 전용) — Play Console 입력값 · 산출물 노트

## 1. 앱 정보
- 앱 이름: 초간단독서기록 (영문: Simple Reading Log)
- 패키지명: `com.jootaanim.readinglog`
- 버전: **`1.0.1` (versionCode 2)** — 무료 + AdMob 배너 광고 전용 (인앱 결제 없음)
- minSdk 26 / targetSdk 36 / compileSdk 36
- 카테고리 제안: **도서/참고자료** · 타깃 연령: 만 18세 이상(계정·소셜 없음, 3세 이상 등급 가능)
- 스토어 문구: `playstore_listings_10lang.json` / `.md` (10개 언어 — `downloads/reading-log-store-v1.0.0/`)
- 개인정보처리방침: https://jootaanim.github.io/reading-log/privacy-policy.html
- 문의 페이지: https://jootaanim.github.io/reading-log/contact.html
- 앱 홈: https://jootaanim.github.io/reading-log/

## 2. AdMob (계정 `psdus0331@gmail.com`, 퍼블리셔 `pub-4656291081553950`) — 유지
- AdMob 앱: **Simple Reading Log** (Android, 스토어 미등록) · 내부 ID `9545147943`
- **앱 ID**: `ca-app-pub-4656291081553950~9545147943` → `app/build.gradle.kts` `manifestPlaceholders["admobAppId"]`
- **배너 `banner_main`**: `ca-app-pub-4656291081553950/5561194574` → `res/values*/strings.xml` `admob_banner_unit_id`
- 증빙: `downloads/reading-log-admob-v1.0.0-evidence/` (앱 이름·생성 완료·앱 설정(앱 ID)·배너 이름·배너 생성 ID 스크린샷 5장 + `IDS.txt`)
- 디버그 빌드: Google 공식 테스트 배너(`…/6300978111`)·테스트 앱 ID(`…~3347511713`)로 덮어쓰기. 릴리스 산출물에 테스트 ID 0건.

## 3. 인앱 결제 — 완전 제거 (v1.0.1)
- 개인 계정의 결제 프로필·주소 공개 정책 때문에 사용자가 **"인앱 빼고 광고로만"**을 확정(2026-12-29 21:43).
- v1.0.0(versionCode 1)에 포함됐던 Google Play Billing(`billing-ktx:8.3.0`), `BillingManager`, `AdFreeStore`, `remove_ads` 상품·UI·문자열(10개 언어 19키), `com.android.vending.BILLING` 권한, `billing_enabled` bool, 광고 제거 스크린샷 2장(`04_settings_remove_ads.png`, `05_ad_removed.png`)을 모두 제거.
- v1.0.1 산출물에서 `BILLING` · `billingclient` · `remove_ads` · `BillingManager` · `AdFreeStore` **0건** 검증.

## 4. 개인 계정 정책 체크
- 권한: `INTERNET`, `ACCESS_NETWORK_STATE`, `com.google.android.gms.permission.AD_ID` (+ AdMob SDK가 병합하는 `ACCESS_ADSERVICES_AD_ID`·`ACCESS_ADSERVICES_ATTRIBUTION`·`ACCESS_ADSERVICES_TOPICS`·`WAKE_LOCK`·`FOREGROUND_SERVICE`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) — **BILLING 0건**
- 카메라·연락처·위치·저장소 전체 권한 없음 (백업은 SAF 파일 선택기)
- 데이터 보안: 책·메모·독서 시간은 기기 내 저장 → 수집하지 않음. AdMob `기기 또는 기타 ID`(광고) 신고, **광고 ID: 예**
- 문의하기 · 앱 정보: 헤더 ⓘ + 더보기 (`psdus`, `psdus0331@gmail.com`)
- 앱 소스·공개 문서에 개인정보(이름·전화번호·개인 이메일·주소) 0건, 운영자명 `psdus`·`psdus0331@gmail.com`만.

## 5. 스토어 등록 세트 — `downloads/reading-log-store-v1.0.0/`
- `icon-512.png` (512×512 RGB, 확정 1번 아이콘 `downloads/reading-icons/01-blue-open-book.png`)
- `feature-graphic-1024x500.png` (1024×500 RGB, 실제 플레이 화면 목업)
- `screenshots/` — **광고·결제 UI 없는 1080×1920 PNG 3장** (Robolectric NATIVE 렌더 후 시각 검수):
  - `01_bookshelf.png` — 책장(읽는 중 3권 + 진입률 막대 + 1탭 완독 버튼, 완독 2 · 읽고 싶은 2)
  - `02_timer.png` — 독서 타이머(오늘 38분 · 해리 포터 00:12:34 일시정지 · 최근 기록)
  - `03_stats.png` — 월별 통계(이번 달 완독 2권 · 1024페이지 · 1시간 22분 + 최근 6개월 막대 그래프)
  - v1.0.0의 `04_settings_remove_ads.png` · `05_ad_removed.png` 삭제(광고 제거 스크린샷 0건)
- `playstore_listings_10lang.json` / `.md` — v1.0.1, 광고 제거·가격 문구 제거
- `NOTES.md` — 이 파일 복사본

## 6. 빌드 산출물 · 검증
- APK: `downloads/reading-log-v1.0.1-adonly.apk` (9,219,071 B · MD5 `0f78f3b6af2033d1302c7a780df33df3` · SHA-256 `058e684e0cdfba7ff9d0179ad0f4720af611186e1553754ce6bd74115b41454a`)
- AAB: `downloads/reading-log-v1.0.1-adonly.aab` (8,272,533 B · MD5 `035e906f033a8c7b0efdc766c2a97e44` · SHA-256 `6aac2b00dc6e1ae78ef6acabeffe7eb8b0225244e0ab27b3fa59aec5b6f95357`)
- 키스토어: `downloads/reading-log-keystore/reading-log-upload.jks` (alias `reading-log-upload`, 비밀번호 같은 폴더 `keystore.properties`, chmod 600 — Git 미커밋). v1.0.0과 **동일한 고정 키**.
  - SHA-256 `21:E0:36:B0:6E:B1:C3:39:AC:9D:79:22:2E:EA:99:C8:55:E2:27:CB:22:79:72:CB:37:04:31:85:36:BB:79:B2`
  - SHA-1 `25:E7:C3:86:97:02:C3:34:AE:DB:9F:25:DE:65:E9:AD:B6:BF:69:80`
- 서명 검증: `apksigner verify` — Verifies(v2 true / v3 true, signer SHA-256 동일), `zipalign -c -p 4` OK, `jarsigner -verify` AAB `jar verified.`
- `aapt2 dump badging` — `com.jootaanim.readinglog` **versionCode 2 / versionName 1.0.1** · minSdk 26 / targetSdk 36 · `uses-permission`에 BILLING 없음
- 0건 검증: APK(987 엔트리)·AAB(991 엔트리) 모든 엔트리에서 `com.android.vending.BILLING`, `com.android.billingclient`, `billingclient`, `remove_ads`, `BillingManager`, `AdFreeStore` **0건**. AdMob 앱 ID `…~9545147943` · 배너 ID `…/5561194574` 포함 확인.
- Robolectric API 35 테스트: **debug 78건 · release 78건 전부 통과**(실패 0·건너뜀 0). `AdOnlyTest` 10건이 소스·리소스·매니페스트·10개 언어 공지·배너 동작·APK/AAB/DEX 0건·AdMob ID·공개 문서를 검사.

## 7. 저장소 · CI · Pages
- GitHub: https://github.com/jootaanim/reading-log · 커밋 `fdf5da2` (v1.0.1 광고 전용)
- CI: GitHub Actions `android.yml` — `testDebugUnitTest testReleaseUnitTest` → `assembleDebug` → `assembleRelease bundleRelease`
- **Android CI run `52630140391`** (커밋 `fdf5da2`) — 성공
- Pages: `main` /docs — https://jootaanim.github.io/reading-log/ · `/privacy-policy.html` · `/contact.html` (v1.0.1 반영)

## 8. Drive 업로드 — 재다운로드 MD5 일치 확인
- Drive `apps` 폴더(`1m373pkIvKEvweg5TpLSdfMegD_zxqo8k`)
- APK ID `1ODOKfWre3oTmob6U-VojiLO-v4tNzUwN` — https://drive.google.com/file/d/1ODOKfWre3oTmob6U-VojiLO-v4tNzUwN/view?usp=drivesdk · 재다운로드 MD5 `0f78f3b6af2033d1302c7a780df33df3` 일치
- AAB ID `1_MphtTOO5CtzBJPwvu_mmaTmVsuOLtc4` — https://drive.google.com/file/d/1_MphtTOO5CtzBJPwvu_mmaTmVsuOLtc4/view?usp=drivesdk · 재다운로드 MD5 `035e906f033a8c7b0efdc766c2a97e44` 일치

## 9. 최종 반영값 (2026-12-30)
- v1.0.1 광고 전용 재빌드 완료. Play Console 등록·업로드는 하지 않음(계정 차단 중).
