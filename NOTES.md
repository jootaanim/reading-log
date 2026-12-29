# 초간단독서기록 v1.0.0 — Play Console 입력값 · 산출물 노트

## 1. 앱 정보
- 앱 이름: 초간단독서기록 (영문: Simple Reading Log)
- 패키지명: `com.jootaanim.readinglog`
- 버전: `1.0.0` (versionCode 1)
- minSdk 26 / targetSdk 36 / compileSdk 36
- 카테고리 제안: **도서/참고자료** · 타깃 연령: 만 18세 이상(계정·소셜 없음, 3세 이상 등급 가능)
- 스토어 문구: `playstore_listings_10lang.json` / `.md` (10개 언어, 제목 ≤30 · 간단 설명 ≤80 · 전체 설명 ≤4000 · 출시 노트 ≤500 검증 통과)

## 2. AdMob (계정 `psdus0331@gmail.com`, 퍼블리셔 `pub-4656291081553950`)
- AdMob 앱: **Simple Reading Log** (Android, 스토어 미등록) · 내부 ID `9545147943`
- **앱 ID**: `ca-app-pub-4656291081553950~9545147943` → `app/build.gradle.kts` `manifestPlaceholders["admobAppId"]`
- **배너 `banner_main`**: `ca-app-pub-4656291081553950/5561194574` → `res/values*/strings.xml` `admob_banner_unit_id`
- 증빙: `downloads/reading-log-admob-v1.0.0-evidence/` (앱 이름·생성 완료·앱 설정(앱 ID)·배너 이름·배너 생성 ID 스크린샷 5장 + `IDS.txt`)
- 디버그 빌드: Google 공식 테스트 배너(`…/6300978111`)·테스트 앱 ID(`…~3347511713`)로 덮어쓰기. 릴리스 산출물에 테스트 ID 0건.

## 3. 인앱 결제 (광고 제거)
- 라이브러리: `com.android.billingclient:billing-ktx:8.3.0` (7.1.1 미사용)
- 상품 ID: `remove_ads` (Google Play 1회성 비소모성, **₩2,900**)
- Play Console 인앱 상품 생성·가격 활성화는 결제 프로필·정산 계좌·세무 정보 등록 후 진행합니다.

## 4. 개인 계정 정책 체크
- 권한: `INTERNET`, `ACCESS_NETWORK_STATE`, `com.google.android.gms.permission.AD_ID` (+ Google Play 앱이 병합하는 `com.android.vending.BILLING`)
- 카메라·연락처·위치·저장소 전체 권한 없음 (백업은 SAF 파일 선택기)
- 데이터 보안: 책·메모·독서 시간은 기기 내 저장 → 수집하지 않음. AdMob `기기 또는 기타 ID`(광고) 신고, **광고 ID: 예**
- 문의하기 · 앱 정보: 헤더 ⓘ + 더보기 (`psdus`, `psdus0331@gmail.com`)
- 개인정보처리방침: https://jootaanim.github.io/reading-log/privacy-policy.html
- 문의 페이지: https://jootaanim.github.io/reading-log/contact.html
- 앱 홈: https://jootaanim.github.io/reading-log/
- Play Console 등록·업로드·심사 제출은 **하지 않음** (브리프 지시).

## 5. 스토어 등록 세트 — `downloads/reading-log-store-v1.0.0/`
- `icon-512.png` (512×512 RGB, 확정 1번 아이콘 `downloads/reading-icons/01-blue-open-book.png`)
- `feature-graphic-1024x500.png` (1024×500 RGB, 실제 플레이 화면 목업)
- `screenshots/` — **광고 없는 1080×1920 PNG 5장** (Robolectric NATIVE 렌더 후 시각 검수):
  - `01_bookshelf.png` — 책장(읽는 중 3권 + 진입률 막대 + 1탭 완독 버튼, 완독 2 · 읽고 싶은 2)
  - `02_timer.png` — 독서 타이머(오늘 38분 · 해리 포터 00:12:34 일시정지 · 최근 기록)
  - `03_stats.png` — 월별 통계(이번 달 완독 2권 · 1024페이지 · 1시간 22분 + 최근 6개월 막대 그래프)
  - `04_settings_remove_ads.png` — 더보기: 광고 제거 카드(₩2,900 · 구매 복원 · Play 연결됨) + 백업·복원
  - `05_ad_removed.png` — 구매 완료: `광고 제거 완료 ✓` 배지 + 가격 버튼 숨김
- `playstore_listings_10lang.json` / `.md`

## 6. 빌드 산출물 · 검증 (빌드 후 채움)
- APK: `downloads/reading-log-v1.0.0.apk`
- AAB: `downloads/reading-log-v1.0.0.aab`
- 키스토어: `downloads/reading-log-keystore/reading-log-upload.jks` (alias `reading-log-upload`, 비밀번호 같은 폴더 `keystore.properties`, chmod 600 — Git 미커밋)

## 7. 저장소 · CI · Pages (배포 후 채움)
- GitHub: https://github.com/jootaanim/reading-log
- CI: GitHub Actions `android.yml` — `testDebugUnitTest testReleaseUnitTest` → `assembleDebug` → `assembleRelease bundleRelease`

## 8. 최종 반영값 (2026-12-29)
- AdMob 앱 `Simple Reading Log` (ID `9545147943`) · 앱 ID `ca-app-pub-4656291081553950~9545147943` · 배너 `banner_main` `ca-app-pub-4656291081553950/5561194574` → 소스·리소스·매니페스트 반영 완료(placeholder 0건, 릴리스 산출물에 Google 테스트 ID 0건).
- Robolectric API 35 테스트: **debug 100건 · release 100건 전부 통과**(실패 0·건너뜀 0). `BillingTest`가 DEX 안 `billing@@8.3.0` 포함·`7.1.1` 0건을 확인.
- 고정 업로드 키: `downloads/reading-log-keystore/reading-log-upload.jks` (alias `reading-log-upload`, PKCS12, RSA 2048, ~2054-05-16)
  - SHA-256 `21:E0:36:B0:6E:B1:C3:39:AC:9D:79:22:2E:EA:99:C8:55:E2:27:CB:22:79:72:CB:37:04:31:85:36:BB:79:B2`
  - SHA-1 `25:E7:C3:86:97:02:C3:34:AE:DB:9F:25:DE:65:E9:AD:B6:BF:69:80`

### 산출물
| 구분 | 파일 | 크기 | MD5 | SHA-256 |
|---|---|---|---|---|
| APK | `downloads/reading-log-v1.0.0.apk` | 9,547,846 B | `ad7e828be62b5b596510b5a7b7b0674a` | `3d72a2f548213c7dd377506034a85594c375a2c404a33fa9a21796a9bb16ad4a` |
| AAB | `downloads/reading-log-v1.0.0.aab` | 8,587,322 B | `8b04bea70a243bd935b00f547ca60d85` | `6cca69adf687e7e6798bd11518999589476a781712d6b7cc3825a7485b806537` |

- 검증: `apksigner verify` — Verifies (v1 true[min-sdk 21 기준] / v2 true / v3 true), `zipalign -c -p 4` OK, `jarsigner -verify` AAB `jar verified.`, `aapt2 dump badging` `com.jootaanim.readinglog` vc1/vn1.0.0 · minSdk 26/target 36 · 권한 INTERNET·ACCESS_NETWORK_STATE·AD_ID·BILLING(+AdMob 병합) · APPLICATION_ID `…~9545147943` · 리소스 `…/5561194574`·`v1.0.0`.
- Drive `apps` 폴더(`1m373pkIvKEvweg5TpLSdfMegD_zxqo8k`) 업로드 → 재다운로드 **MD5·바이트 완전 일치**:
  - APK ID `1NyEFkOpvW6yFn_DkRMUYlPwztIjSfaAJ` — https://drive.google.com/file/d/1NyEFkOpvW6yFn_DkRMUYlPwztIjSfaAJ/view?usp=drivesdk
  - AAB ID `1RoDrnH5fIW-NdKmRIflsGriCRJplTPlP` — https://drive.google.com/file/d/1RoDrnH5fIW-NdKmRIflsGriCRJplTPlP/view?usp=drivesdk

### GitHub · CI · Pages
- 저장소(공개): https://github.com/jootaanim/reading-log — 커밋 `faef95d`(v1.0.0 소스·리소스·테스트·docs·아이콘·도구 79파일) → `cc7033c`(ci: `.github/workflows/android.yml` 웹 커밋, 로컬 `reading-workflow.yml`과 동일·YAML 파싱 OK — job 1개·step 6개).
- Pages: `main` /docs (`docs/.nojekyll`), https://jootaanim.github.io/reading-log/ · `/privacy-policy.html` · `/contact.html` · `/icon-512.png` → **모두 HTTP 200**, 내용에 앱 이름·AdMob 고지·`remove_ads`·`com.android.vending.BILLING`·운영자/이메일 포함, 금지 브랜드명 0건.
- **Android CI run `52518360338` → `success`** (2026-12-29 21:20 KST, `test-and-build`): 테스트(debug 100 + release 100) → assembleDebug → assembleRelease/bundleRelease 전부 성공.
- Play Console 앱 생성·AAB 업로드·심사 제출은 하지 않음(브리프 지시). 실기기 동작 미검증(에뮬레이터 없음).
