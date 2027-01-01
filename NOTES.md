# 초간단독서기록 v1.0.3 — 제목·저자 검색 · 한국어판 우선 ISBN 조회 · 앱 공유/개발자 앱 (2027-01-01)

- 버전: **`1.0.3` (versionCode 4)** — 무료 + AdMob 배너 광고 전용 (인앱 결제 없음)
- 패키지명: `com.jootaanim.readinglog` · minSdk 26 / targetSdk 36
- 변경 요약
  1. **책 추가 다이얼로그 → 제목·저자로 책 찾기**: 검색어 입력 + `전체·제목·저자` 범위 칩 + 검색 버튼. 빈 검색어는 인라인 안내(`검색할 제목이나 저자를 입력해 주세요`)만 보여 주고 API를 호출하지 않음. 제목칸이 이미 채워져 있으면 그 제목으로 검색.
  2. **후보 다이얼로그 공통화**: 검색어 수정 + 범위 칩 재검색, 후보마다 제목·저자·출판사·쪽수·언어 배지(KO/EN/JA)·표지 썸네일 표시. 후보 선택 시 제목·저자·출판사·ISBN·총 페이지·책 소개 + 공식 표지 자동 적용(기존 표지가 있으면 사용/유지 선택). 결과 없음·네트워크 오류·빈 검색어 안내, `CancellationException` 재전파 가드 유지.
  3. **ISBN 한국어판 우선 조회**: `IsbnUtils.isKoreanIsbn`(97889·97911), `BookApi.containsHangul`/`normalizeLanguage`/`isKoreanCandidate`/`koreanFirst`/`pickBestIsbnCandidate`(정확 ISBN 일치 우선 → 한국어 판본 우선). Google Books `isbn:`/검색에 `langRestrict=ko` 1차 → 결과가 없거나 한국어 후보가 없을 때만 언어 제한 해제 폴백 → Open Library 폴백. ISBN 스캔이 외국어 판본만 찾으면 ‘다른 언어 판본을 찾았어요’ 안내에서 `한국어판 검색`(제목 검색)으로 연결, 결과 없음 안내에는 `제목·저자로 검색` 추가.
  4. **더보기 탭 공유·더 알아보기**: `앱 공유하기`(ACTION_SEND + ACTION_CHOOSER, 앱 이름·소개·Play 링크 `https://play.google.com/store/apps/details?id=com.jootaanim.readinglog`), `개발자의 다른 앱 보기`(ACTION_VIEW → `https://jootaanim.github.io/`).
  5. **AdMob 연령 등급**: `MobileAds.initialize` 직전 `RequestConfiguration.setMaxAdContentRating(MAX_AD_CONTENT_RATING_G)` 전역 적용(성인 광고 제외).
  6. **헤더 ⓘ 버튼 제거**: 상단 헤더의 문의하기·앱 정보 ⓘ 아이콘을 없애고 `문의하기 · 앱 정보`(운영자·이메일·문의 페이지·개인정보처리방침·버전)와 `앱 공유하기`·`개발자의 다른 앱 보기`를 모두 더보기(설정) 탭에서만 접근하도록 일원화.
  7. 문자열 10개 언어 **188키**(`tools/gen_strings.py`, v1.0.3), docs/privacy-policy·contact·index 버전 1.0.3 갱신.
- 검수 스크린샷: `downloads/reading-log-v1.0.3-screenshots/` (04_add_book_search.png · 05_search_candidates.png · 06_isbn_foreign.png · 07_more_share.png, 1080×1920 Robolectric NATIVE 렌더)
- 테스트: `BookLookupTest`(한국 ISBN 판별·범위/`langRestrict` URL·한국어 우선 정렬·폴백·중복 ISBN 한국어 선택), `SearchFlowTest`, `MoreShareTest`, `SearchScreenshotTest` 신규 + 기존 전체 통과.
- 빌드 산출물(디버그): `downloads/reading-log-v1.0.3-debug.apk` — 76,772,218 B · SHA-256 `591cfbc09fdf33b72c72b2134353be911d620af11fa15d7f4a3a6d9b9df2ff2b` · MD5 `3118bd3abb35d331b9178355834d5037` (Google 공식 테스트 광고 ID, 미서명).
- 미검증: 실기기 UI·실제 네트워크에서의 Google Books/Open Library 응답(이 작업 환경에서 Google Books API는 무키 429 할당량 초과), `https://jootaanim.github.io/` 루트 페이지는 현재 HTTP 404(저장소 `jootaanim.github.io`에 index.html 없음 → 공개 전 페이지 게시 또는 링크 상수 변경 필요). 릴리스 APK/AAB·서명·Drive 업로드·GitHub 푸시는 메인에서 수행.

---

# 초간단독서기록 v1.0.2 — 기능 추가 · Play Console 입력값 · 산출물 노트

## 1. 앱 정보
- 앱 이름: 초간단독서기록 (영문: Simple Reading Log)
- 패키지명: `com.jootaanim.readinglog`
- 버전: **`1.0.2` (versionCode 3)** — 무료 + AdMob 배너 광고 전용 (인앱 결제 없음)
- minSdk 26 / targetSdk 36 / compileSdk 36
- 카테고리 제안: **도서/참고자료** · 타깃 연령: 만 18세 이상(계정·소셜 없음)
- 스토어 문구: `playstore_listings_10lang.json` / `.md` (10개 언어 — `downloads/reading-log-store-v1.0.0/`)
- 개인정보처리방침: https://jootaanim.github.io/reading-log/privacy-policy.html
- 문의 페이지: https://jootaanim.github.io/reading-log/contact.html
- 앱 홈: https://jootaanim.github.io/reading-log/

## 2. v1.0.2 신규 기능 (2027-01-01)
1. **책 표지 사진 촬영 · 앨범 선택 · 내부 저장**
   - 책 추가/수정 다이얼로그 상단에 표지 미리보기 + `표지 사진 찍기` · `앨범에서 선택` · `바코드(ISBN) 스캔` · `표지 사진으로 책 정보 찾기` · `표지 지우기`
   - 촬영/선택 사진은 최대 1000px·JPEG 품질 85로 축소(EXIF 회전 보정)해 앱 내부 저장소 `filesDir/covers` 에만 저장(`CoverStore`). 파일 이름만 DB `books.cover_path` 에 기록
   - 서재 카드·상세 헤더에 썸네일 표시(사진 없으면 기존 색상+첫 글자 표지)
   - `CAMERA` 런타임 권한 요청 · 거부 시 안내 다이얼로그(설정 열기 / 앨범에서 선택 / 취소), 카메라 없는 기기도 `uses-feature required=false` 로 설치 가능
   - `FileProvider`(`${applicationId}.fileprovider`) + `res/xml/file_paths.xml`(files/covers, cache/camera) — 카메라 촬영 원본은 `cacheDir/camera` 임시 파일로 받아 저장 후 삭제
2. **표지 사진 → 온디바이스 OCR → 공개 도서 API 책 정보 검색**
   - Google ML Kit Text Recognition 번들 모델(한국어 `text-recognition-korean:16.0.1` + 라틴 `text-recognition:16.0.1`)로 표지 글자 줄 추출(두 인식기 결과 합침)
   - `OcrQueryExtractor`: boundingBox 높이(글자 크기)가 큰 상위 3줄을 검색어로, 가격·ISBN 숫자·URL·숫자 위주 줄은 제외
   - 검색: 1차 **Google Books API**(`volumes?q=…&maxResults=8&printType=books`) → 2차 **Open Library**(`search.json?q=…&limit=5`)
   - 후보 다이얼로그: 상단에 수정 가능한 검색어 입력창 + `검색` 버튼(다시 검색), 후보 목록(썸네일·제목·저자·출판사·쪽수)
   - 후보 선택 시 제목·저자·출판사·총 페이지·ISBN·책 소개 자동 입력 + **공식 표지 사용 / 내 사진 유지** 선택
   - 오프라인·검색 실패: "책 정보를 불러오지 못했어요. 인터넷 연결을 확인하고 다시 시도해 주세요." + `다시 시도`/`직접 입력`
3. **ISBN 바코드 스캔**
   - `BarcodeScanActivity`: CameraX(1.4.2) Preview + ImageAnalysis, ML Kit Barcode Scanning(17.3.0 번들, EAN-13·EAN-8·CODE-128)
   - ISBN(978/979 ISBN-13, ISBN-10 → ISBN-13 변환) 인식 즉시 Google Books `isbn:{isbn}` → Open Library `api/books?bibkeys=ISBN:{isbn}&jscmd=data` → 공식 표지 다운로드(`covers.openlibrary.org/b/isbn/{isbn}-L.jpg` 폴백)
   - 카메라 권한 거부·카메라 열기 실패 시 ISBN 숫자 직접 입력 폴백 (ISBN 검증 실패: "ISBN 형식이 아니에요. 숫자를 다시 확인해 주세요.")
   - 일치하는 책이 없으면 "일치하는 책 정보를 찾지 못했어요. 표지 사진 검색이나 직접 입력을 이용해 주세요"
4. **DB v2** — `books` 에 `publisher`, `isbn`, `description`, `cover_path` 추가(v1→v2 `ALTER TABLE` 마이그레이션, 기존 책 유지). JSON 백업에도 새 필드 포함(CSV 헤더는 그대로)
5. **10개 언어 171키** (`gen_strings.py`), 버전 라벨 v1.0.2, 더보기 안내 문구에 "표지/ISBN 검색 실행 시에만 검색어·ISBN 전송" 반영

## 3. 의존성 추가
- `androidx.camera:camera-core/camera-camera2/camera-lifecycle/camera-view:1.4.2`
- `com.google.mlkit:text-recognition:16.0.1`, `com.google.mlkit:text-recognition-korean:16.0.1`, `com.google.mlkit:barcode-scanning:17.3.0` (모두 번들 모델 — Play 서비스 모델 다운로드 없이 오프라인에서도 바로 동작)
- `compileOnly("com.google.guava:listenablefuture:1.0")` — CameraX `ProcessCameraProvider` 의 `ListenableFuture` 컴파일용(런타임은 guava 31.1-android 가 제공, 중복 클래스 방지 위해 compileOnly 설정에서만 버전 강제)

## 4. 개인정보처리방침·스토어 문구
- `docs/privacy-policy.html` (v1.0.2, 시행일 2027-01-01): 4장 "카메라 · 표지 사진 · ISBN 검색" 추가 — CAMERA 권한은 표지 촬영·ISBN 바코드 스캔에만, OCR·바코드 처리는 온디바이스(기기 안), 사용자가 표지/ISBN 온라인 검색을 실행할 때만 검색어/ISBN이 Google Books·Open Library로 전송, 공식 표지 선택 시에만 표지 이미지 다운로드. 권한 표에 CAMERA 행 추가, 저장 항목에 출판사·ISBN·소개·표지 사진 추가
- `docs/contact.html`: 버전 1.0.2(versionCode 3), 카메라 권한·책 추가 기능·FAQ 추가
- `docs/index.html`: 버전 1.0.2
- `tools/playstore_listings_10lang.py`: v1.0.2 출시 노트(10개 언어)·개인정보 문구 갱신 → `playstore_listings_10lang.json`/`.md` 재생성

## 5. AdMob (계정 `psdus0331@gmail.com`, 퍼블리셔 `pub-4656291081553950`) — 유지
- 앱 ID: `ca-app-pub-4656291081553950~9545147943` / 배너 `banner_main`: `ca-app-pub-4656291081553950/5561194574`
- 릴리스 APK/AAB 에 실제 ID 포함·Google 테스트 ID 0건 확인. 인앱 결제·BILLING 0건 유지

## 6. 권한
- `INTERNET`, `ACCESS_NETWORK_STATE`, `com.google.android.gms.permission.AD_ID`, `android.permission.CAMERA` (+ AdMob SDK 병합: ACCESS_ADSERVICES_AD_ID/ATTRIBUTION/TOPICS, WAKE_LOCK, FOREGROUND_SERVICE, DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION)
- `uses-feature` camera/any/autofocus 모두 `required=false`

## 7. 빌드 산출물 · 검증
- APK: `downloads/reading-log-v1.0.2.apk` — 74,794,769 B · MD5 `a06dc69bdeb7eac372a0fd19a8c3cde5` · SHA-256 `a28d8ba4a8d8625161e117d4dc3ac104380dce818d03da3bff4cfe5320816657` · Drive ID `1ct6u5m9LpsKDjBOc_z32tfw_mHOrtwb-`
- AAB: `downloads/reading-log-v1.0.2.aab` — 37,703,183 B · MD5 `bb9785bebc00ae14cb6f576e2285d42e` · SHA-256 `75a8a5faf117b43e3561a0faeab9c4c8fcb8918fc772e088f481d2122714cb15` · Drive ID `13kcwmQL8avwBurmmP8rOCsSigEGMaqEv`
- 크기 변화: v1.0.1 APK 9,219,071 B → 74,794,769 B (+65.6 MB), AAB 8,272,533 B → 37,703,183 B (+29.4 MB). 대부분 번들 ML Kit 네이티브 라이브러리(4 ABI: `libmlkit_google_ocr_pipeline.so` 약 41 MB, `libbarhopper_v3.so` 약 20 MB)와 ML Kit DEX(약 21 MB). AAB 는 기기별 ABI 분할로 실제 다운로드는 더 작음(arm64-v8a 기준 네이티브 약 16 MB)
- 서명: v1.0.1 과 동일한 고정 업로드 키 — SHA-256 `21:E0:36:B0:6E:B1:C3:39:AC:9D:79:22:2E:EA:99:C8:55:E2:27:CB:22:79:72:CB:37:04:31:85:36:BB:79:B2`, SHA-1 `25:E7:C3:86:97:02:C3:34:AE:DB:9F:25:DE:65:E9:AD:B6:BF:69:80`
  - `apksigner verify`: Verifies — v2 true / v3 true, signer SHA-256 일치. `zipalign -c -p 4` OK. AAB `jarsigner -verify` 정상·`keytool -printcert` 동일 지문
  - `aapt2 dump badging`: `com.jootaanim.readinglog` versionCode 3 / versionName 1.0.2 · CAMERA 권한 포함 · uses-feature-not-required camera
- 0건 검증: APK(1,064 엔트리)·AAB(1,070 엔트리) 전 엔트리에서 `com.android.vending.BILLING`·`billingclient`·`BillingManager`·`AdFreeStore`·`remove_ads` 0건, 개인정보(이름·전화·개인 메일) 0건, Google 테스트 AdMob ID 0건. (바이너리 ML 모델 파일 안의 임의 바이트에서 영문 브랜드 단어와 같은 4글자 부분 문자열이 우연히 검출되나 사람이 읽는 텍스트·브랜드는 아님)
- Drive `apps` 폴더 업로드 → **재다운로드 MD5 일치 검증**: AAB 는 재다운로드(`downloads/reading-log-v1.0.2-drive-verify.aab`) MD5 일치, APK 는 64 MiB 초과로 gog 재다운로드 제한 → Drive 서버 `md5Checksum`·`sha256Checksum` 이 로컬과 완전 일치 확인
- **규칙 #11 자동 정리**: 이전 버전 `reading-log-v1.0.1-adonly.apk`(`1ODOKfWre3oTmob6U-VojiLO-v4tNzUwN`) · `reading-log-v1.0.1-adonly.aab`(`1_MphtTOO5CtzBJPwvu_mmaTmVsuOLtc4`) → `gog drive delete --force` 로 휴지통 이동(`trashed: true`, `--permanent` 미사용, 30일 내 복구 가능)

## 8. 테스트 · 검수 스크린샷
- 테스트 108건 (기존 78 + 신규 30): `BookLookupTest` 15 · `CoverLookupFlowTest` 14 · `CoverScreenshotTest` 1
- 로컬 검증(호스트 부하로 클래스별 분할 실행, 모두 통과): BookLookupTest · CoverLookupFlowTest · CoverScreenshotTest · MainActivityTest 29 · AdOnlyTest 10 · ScreenshotRenderTest 1 · ReadingStoreTest 13 · ReadingStatsTest 8 · BackupCodecTest 8 · BrandingAndLocaleTest 9
- GitHub Actions CI(`android.yml`): debug+release 테스트 전체 + assembleDebug + assembleRelease/bundleRelease — run `53080328857` (commit `c6b56de`) **success**, run `53083869152` (commit `9e4cb6d`) **success**
- 검수 스크린샷(1080×1920, Robolectric NATIVE 실제 렌더): `downloads/reading-log-v1.0.2-screenshots/`
  - `01_add_book_cover_buttons.png` — 책 추가 화면(표지 미리보기 + 표지 사진 찍기 / 앨범에서 선택 / 바코드(ISBN) 스캔)
  - `02_cover_search_candidates.png` — 표지 OCR 검색 후보 선택(수정 가능한 검색어 + 후보 4권: 썸네일·제목·저자·출판사·쪽수)
  - `03_isbn_book_filled.png` — ISBN 바코드로 책 정보·공식 표지 자동 입력된 추가 화면
  - `04_shelf_with_covers.png` — 표지가 적용된 서재(책 목록)

## 9. 저장소 · CI · Pages
- GitHub: https://github.com/jootaanim/reading-log · 기능 커밋 `c6b56def7435e87f567f8bdf6aeab045c867c05d`
- CI run: https://github.com/jootaanim/reading-log/actions/runs/53080328857 — success
- 후속 테스트 최적화 커밋 `9e4cb6d3ae32e2933e37b6cc37919906c2537bb3`(AdOnlyTest 산출물 스캔 대용량 최적화) → CI run `53083869152` success
- Pages 배포: run `53080327006` (commit `c6b56de`) success — https://jootaanim.github.io/reading-log/ · `/privacy-policy.html` · `/contact.html` 모두 HTTP 200, `버전 1.0.2`·CAMERA·Google Books·Open Library·온디바이스 문구 확인

## 10. 미검증 사항
- 실기기(에뮬레이터 없음): 카메라 촬영 화면, CameraX 실시간 바코드 스캔, ML Kit OCR 실제 인식률, Google Books/Open Library 실네트워크 응답은 실기기에서 확인 필요. Robolectric 테스트(가짜 OCR 엔진·가짜 API·실제 비트맵 인코딩/디코딩)로 로직과 UI 흐름만 검증
