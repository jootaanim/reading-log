# 초간단독서기록 (Simple Reading Log)

책을 **읽는 중 / 완독 / 읽고 싶은 책**으로 정리하고, **1탭 완독 기록**과 **독서 타이머**로 남기는 가장 가벼운 안드로이드 독서기록 앱입니다.
로그인·회원가입·구독 없이 모든 책·메모·독서 시간을 **기기 내 SQLite 데이터베이스(`reading_log.db`)에만 영구 보관**합니다. CSV·JSON 백업과 복원은 무료입니다.

- 패키지명: `com.jootaanim.readinglog`
- 버전: `1.0.5` (versionCode 6) — 무료 · AdMob 광고 전용(인앱 결제 없음)
- 최소 지원: Android 8.0 (API 26) / targetSdk 36
- 언어: 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 (10개 언어 + 영어 폴백)
- 광고: 하단 **Google AdMob 배너**만 표시 · `MobileAds.initialize` 직전 전역 `RequestConfiguration`으로 **전체이용가(G 등급) 상한**을 적용해 18세 이상 성인·도박·주류·데이팅 광고 제외 (릴리스 앱 ID `ca-app-pub-4656291081553950~9545147943` · `banner_main` `ca-app-pub-4656291081553950/5561194574` / 디버그 빌드는 Google 공식 테스트 ID). **인앱 결제·구독·광고 제거 상품이 없습니다** — `com.android.vending.BILLING` 권한, `billingclient`, `remove_ads`는 소스·리소스·APK/AAB 어디에도 없습니다.
- 저장: 책·메모·독서 세션·설정·표지 사진은 **기기 내부에만 저장** — 계정·로그인·서버 없음
- 권한: `INTERNET` · `ACCESS_NETWORK_STATE` · `AD_ID` · `CAMERA`(표지 촬영·ISBN 바코드 스캔에만 · 런타임 요청) — 카메라 권한이 없어도 앨범 선택·ISBN 직접 입력으로 모든 기능 사용 가능

## 주요 기능

### 1) 책장 (`책장` 탭)
- 상태 필터 칩 **읽는 중 / 완독 / 읽고 싶은** (권수 표시), 검색(제목·저자·메모)
- **1탭 완독 기록**: 읽는 중인 책 카드의 `완독 기록` 버튼 한 번으로 완독 날짜 저장 + 총 페이지가 있으면 현재 페이지를 끝까지 채움
- **제목·저자로 책 찾기**: 책 추가 다이얼로그에서 책 제목이나 저자 이름을 입력해 검색(검색 범위 **전체 / 제목 / 저자**). v1.0.4 조회 순서: **국립중앙도서관 ISBN 서지정보 OpenAPI(더보기에서 인증키 입력 시) → 알라딘 공개 도서 검색(키 불필요, 한글) → Google Books API(`langRestrict=ko` 한국어 우선 → 결과가 없으면 제한 해제 폴백) → Open Library(마지막, 매쿤·라이샤워 로마자 제목·저자는 차단)** — 후보 목록(제목·저자·출판사·쪽수·언어 배지 KO/EN/JA·표지 썸네일)에서 책을 고르면 제목·저자·출판사·ISBN·총 페이지·책 소개와 공식 표지가 자동 입력되고, 후보 화면에서 검색어·범위를 고쳐 바로 재검색할 수 있음. 결과 없음·네트워크 오류·빈 검색어는 안내 문구 표시
- 직접 입력(제목·저자·출판사·ISBN·총 페이지·현재 페이지·상태·별점 ★1~5·표지 색상 8종·한줄평) — 외부 도서 DB 없이도 어떤 책이든 등록
- **표지 사진**: `표지 사진 찍기`(카메라) · `앨범에서 선택`(갤러리) — 고른 사진은 최대 1000px JPEG 로 줄여 앱 내부 저장소(`files/covers`)에만 보관하고, 서재 카드·상세 화면에 썸네일로 표시(사진이 없으면 색상+첫 글자 표지). `표지 지우기`로 색상 표지로 되돌릴 수 있음
- **표지 사진으로 책 정보 찾기**: 찍은/고른 표지 사진에서 **온디바이스 OCR**(Google ML Kit Text Recognition 한국어+라틴, 번들 모델)로 글자를 읽어 **글자 높이가 큰 상위 줄**을 검색어로 만들고, 키 없는 공개 도서 API — 1차 **Google Books API**, 2차 **Open Library API** — 로 후보를 찾음. 후보 다이얼로그에서 검색어를 직접 고쳐 재검색할 수 있고, 후보를 고르면 제목·저자·출판사·총 페이지·ISBN·책 소개가 자동 입력되며 **공식 표지 사용 / 내 사진 유지** 중 선택
- **ISBN 바코드 스캔**: CameraX + ML Kit Barcode Scanning(EAN-13 · EAN-8 · CODE-128) 실시간 스캔 화면(`BarcodeScanActivity`) — ISBN 인식 즉시 **한국 ISBN(978-89·979-11)은 국립중앙도서관 ISBN 서지정보(인증키 설정 시) → 알라딘 공개 검색(한글) → Google Books `isbn:` + `langRestrict=ko` → 언어 제한 해제 → Open Library `api/books`(한글 정보만 인정, 로마자 레코드 거부)** 순으로 조회하고, 같은 ISBN 후보 중 정확히 일치하는 `industryIdentifiers`와 **실제 한글 제목·저자·출판사가 있는 판본을 최우선**으로 자동 입력. 한국 ISBN 에서 한글 정보를 못 찾으면 로마자로 덮어쓰지 않고 `한글 책 정보를 찾지 못했어요. 표지 글자를 먼저 확인하거나 직접 입력해 주세요` 안내를 표시. 외국어 판본만 찾으면 ‘다른 언어 판본을 찾았어요’ 안내에서 **한국어판 검색**(제목 검색)으로 바로 이어지고, 일치하는 책이 없으면 안내에서 `제목·저자로 검색`으로 연결. 카메라 권한이 없거나 카메라를 열 수 없으면 ISBN 숫자 직접 입력으로 진행
- 책 상세 다이얼로그: 수정·상태 변경·별점·한줄평·표지 편집, **메모·인용구**(페이지 번호와 함께 추가·삭제), 삭제(확인)
- 진행률 막대와 `120 / 320쪽 · 37%` 표시

### 2) 독서 타이머 (`타이머` 탭)
- 읽을 책 선택(선택 없음 가능), 큰 시계 `HH:MM:SS`, **시작 / 일시정지 / 정지·저장**
- 코루틴 ticker가 1초마다 누적하며 `catch (e: CancellationException) { throw e }` 가드로 일시정지·정지 시 오류 안내가 새지 않음
- 오늘 읽은 시간(저장분 + 진행 중), 최근 독서 기록 5건
- 앱을 벗어나면(`onPause`) 자동 일시정지 후 세션으로 저장해 시간 손실 방지

### 3) 독서 통계 (`통계` 탭)
- **월별 / 연별** 토글: 이번 달·올해 요약(완독 권수 · 총 페이지 · 독서 시간)
- 지표 선택 **완독 권수 / 총 페이지 / 독서 시간** 막대 그래프
  - 월별: 최근 6개월, 연별: 최근 5년 (`BarChartView` 커스텀 뷰)
- 데이터가 없으면 안내 문구 표시

### 4) 더보기 (`더보기` 탭 = 설정)
- **공유 · 더 알아보기 (맨 위 첫 카드)**: `앱 공유하기`(시스템 공유 시트 `ACTION_SEND` text/plain — 앱 이름·짧은 소개·Google Play 링크 `https://play.google.com/store/apps/details?id=com.jootaanim.readinglog`) · `개발자의 다른 앱 보기`(`ACTION_VIEW`로 `https://jootaanim.github.io/` 열기)
- **백업·복원 (무료)**: `CSV 내보내기` · `JSON 백업` · `CSV 가져오기` · `JSON 복원` — 기기 파일 선택기(SAF)로 저장소 권한 없이 동작
  - CSV: UTF-8 BOM, 스프레드시트에서 열 수 있는 12열(`id,title,author,status,total_pages,current_page,rating,cover_color,started_at,finished_at,memo`)
  - JSON: `{"app":"reading-log","version":1, ... books, notes, sessions}` 전체 백업(복원 시 확인 후 현재 기록 교체)
- **도서 검색 API 인증키(선택)**: `국립중앙도서관 ISBN API 인증키` — 설정 시 한국어 책 조회에서 국립중앙도서관 ISBN 서지정보를 먼저 사용. 입력한 인증키는 기기 SharedPreferences에만 저장(빌드타임 키는 gitignore 된 `local.properties`의 `nl.cert.key=...` → `BuildConfig.NL_CERT_KEY`, 기본 빈 문자열 · 저장소에 어떤 키도 하드코딩하지 않음)
- 언어(시스템 + 10개 언어, `attachBaseContext`로 즉시 적용), 테마(시스템·라이트·다크)
- `문의하기 · 앱 정보`(운영자 `psdus`, `psdus0331@gmail.com` 메일 열기/복사, 문의 페이지·개인정보처리방침 링크) — v1.0.3부터 상단 헤더 ⓘ 버튼을 없애고 **더보기(설정) 탭에서만** 열림
- 기기 내 저장 안내·AdMob 고지·버전 표시

## 화면·레이아웃 구조 (광고 비겹침 3단)
```
root_column (세로 LinearLayout)
├─ page_host   (weight = 1, FrameLayout)   ← 헤더 + 현재 탭 화면
├─ banner_slot (wrap, 기본 GONE)            ← AdMob 적응형 배너. 로드 성공 시에만 VISIBLE, 실패 시 GONE
└─ tab_bar     (56dp, 고정)                 ← 책장 / 타이머 / 통계 / 더보기
```
배너가 떠 있으면 본문이 그만큼 줄어들고, 닫혀 있으면(GONE) 높이 0이라 빈 공간이 없습니다. 어떤 상태에서도 배너·탭바가 본문을 가리지 않습니다(테스트로 단언).

## 소스 구조
```
app/src/main/java/com/jootaanim/readinglog/
  MainActivity.kt       진입 Activity, 3단 레이아웃, 4탭, 타이머 코루틴(CancellationException 가드), 백업 SAF, 언어·테마, AdMob 배너
  ShelfScreen.kt        책장 탭(필터·검색·카드·1탭 완독) + 책 추가/상세 다이얼로그 + 메모·인용구
  TimerScreen.kt        타이머 탭(오늘 읽은 시간·타이머 카드·책 선택·최근 기록)
  StatsScreen.kt        통계 탭(월별/연별·지표 선택·요약) + BarChartView
  MoreScreen.kt         더보기 탭(백업/복원·화면·안내) + 문의하기 다이얼로그
  ReadingModels.kt      Book(출판사·ISBN·소개·표지 경로 포함)·BookNote·ReadingSession·BookStatus·BookCovers·Readings
  ReadingStore.kt       ReadingDatabase(SQLiteOpenHelper v2: books·notes·sessions · v1→v2 마이그레이션) · SettingsStore
  ReadingStats.kt       월별·연별 통계 계산(순수 함수)
  BackupCodec.kt        CSV·JSON 백업/복원 변환기
  CoverStore.kt         표지 사진 내부 저장소(filesDir/covers) — 축소·EXIF 회전·저장·불러오기·삭제
  CoverUi.kt            표지 편집 영역(촬영·앨범·바코드·표지로 검색)·후보 선택 다이얼로그·표지 선택·ISBN 조회 흐름
  BookLookup.kt         국립중앙도서관·알라딘·Google Books·Open Library 파서/요청 URL, 로마자 차단·한글 우선 정렬, ISBN 조회·검색, OCR 검색어 추출, ML Kit OCR 엔진
  IsbnUtils.kt          ISBN-10/13 검증·정규화·ISBN-13 변환·문자열에서 ISBN 추출
  BarcodeScanActivity.kt  CameraX + ML Kit 바코드 스캔 화면(ISBN 직접 입력 폴백 포함)
  Ui.kt                 디자인 헬퍼(둥근 카드·pill 버튼·findTagIn …)
app/src/test/java/com/jootaanim/readinglog/
  ReadingStoreTest.kt       SQLite CRUD·검색·정렬·1탭 완독·메모 cascade·세션·replaceAll·설정
  ReadingStatsTest.kt       월별/연별 권수·페이지·시간·버킷·연도 경계
  BackupCodecTest.kt        CSV 이스케이프/파싱·JSON 왕복·잘못된 파일 처리
  MainActivityTest.kt       3단 비겹침·4탭·책장(추가/완독/검색/필터/상세·메모/삭제)·타이머(취소 가드·저장)·통계·백업·문의·다크
  BrandingAndLocaleTest.kt  10개 언어 앱 이름·키 완전성·locales_config·브랜드 표기 0건·언어별 화면
  AdOnlyTest.kt             광고 전용 검증 — BILLING·billingclient·remove_ads 0건(소스·리소스·APK/AAB/DEX), AdMob ID 유지, 배너 동작, 10개 언어 공지, AdMob 전체이용가(G) 상한, 버전 1.0.5
  ScreenshotRenderTest.kt   1080×1920 스토어 스크린샷 3장 실제 렌더
  BookLookupTest.kt         ISBN 검증·정규화·추출, 국립중앙도서관/알라딘/Google Books/Open Library 파싱·폴백, 로마자 차단·한글 우선, OCR 검색어 추출, 표지 저장소, DB v2 마이그레이션
  CoverLookupFlowTest.kt    표지 OCR→후보 선택→자동 입력, ISBN 스캔→자동 입력·결과 없음·네트워크 오류 안내, 카메라 권한 다이얼로그, 매니페스트/개인정보처리방침
  CoverScreenshotTest.kt    v1.0.2 검수 스크린샷 4장 실제 렌더(책 추가·후보 선택·ISBN 자동 입력·표지 적용 서재)
  SearchFlowTest.kt         v1.0.3 제목·저자 검색·범위 칩·빈 검색어 안내·후보 선택 자동 입력·재검색·오류·ISBN 외국어 판본→한국어판 검색
  MoreShareTest.kt          더보기 탭 앱 공유하기(ACTION_SEND/ACTION_CHOOSER)·개발자의 다른 앱 보기(ACTION_VIEW) 검증
  Rule13To16Test.kt         v1.0.5 가이드 13·14·15·16번 일괄 검증(광고 G 등급 상한·더보기 맨 위 공유 카드·헤더 i/문의 제거·불필요 부제 제거)
  SearchScreenshotTest.kt   v1.0.3 검수 스크린샷 4장 실제 렌더(검색 영역·후보 목록·외국어 판본 안내·공유 설정)
tools/
  gen_strings.py            10개 언어 문자열 리소스 생성기(199키)
  gen_assets.py             런처 아이콘·적응형 아이콘·스토어 512 아이콘 생성
  gen_feature.py            피처 그래픽(1024×500) 생성
  playstore_listings_10lang.py  10개 언어 스토어 등록 문구 생성·검증
docs/                 GitHub Pages (index.html · contact.html · privacy-policy.html · icon-512.png)
```

## 빌드·테스트
```bash
export JAVA_HOME=/workspace/tools/jdk-17.0.21.1+2
export ANDROID_HOME=/workspace/tools/android-sdk
export GRADLE_USER_HOME=/workspace/tools/gradle-home
./gradlew testDebugUnitTest testReleaseUnitTest --no-daemon
./gradlew assembleRelease bundleRelease --no-daemon
```
서명은 `RELEASE_SIGNING_PROPERTIES`(또는 환경 변수 `RELEASE_KEYSTORE_FILE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`)로만 주입하며 키·비밀번호는 저장소에 커밋하지 않습니다.

## 배포 정보 (v1.0.5 · 광고 전용)
- GitHub: https://github.com/jootaanim/reading-log · Actions CI(`android.yml`) + GitHub Pages(`/docs`)
- Pages: https://jootaanim.github.io/reading-log/ · [개인정보처리방침](https://jootaanim.github.io/reading-log/privacy-policy.html) · [문의하기](https://jootaanim.github.io/reading-log/contact.html)
- Drive `apps`: APK https://drive.google.com/file/d/11lV-Rwfig2HteopTirengqtk9jpOBSdt/view · AAB https://drive.google.com/file/d/1JeSRVI_OFU6x_bcut6zPCjje8B4KIONt/view
- MD5: APK `5b7d5ccee77e80b3a0c788ce8f47dc57` (74,837,639 B) · AAB `afdac79b0a896d18f8d7b665e7037e51` (37,720,900 B)
- 검수 스크린샷(v1.0.5 렌더): `downloads/reading-log-v1.0.5-screenshots/` (`01_bookshelf.png` 헤더 i 없음 · `04_more_settings.png` 더보기 맨 위 공유 카드)
- v1.0.3·v1.0.4 디버그 APK: `downloads/reading-log-v1.0.4-arm64-debug.apk` (Drive `reading-log-v1.0.4-arm64-debug.apk`, 검수용 · Google 공식 테스트 광고 ID — 규칙 11 대상 아님)
- 이전 v1.0.2 릴리스 파일: Drive `apps`에서 휴지통으로 이동(규칙 #11, `reading-log-v1.0.2.apk`·`reading-log-v1.0.2.aab`) — 로컬 사본은 `downloads/reading-log-v1.0.2.apk` / `.aab`
- v1.0.1(versionCode 2)은 Drive `apps` 폴더에서 휴지통으로 이동(규칙 #11). v1.0.0(versionCode 1, 인앱 결제 포함)의 구 산출물은 `downloads/reading-log-v1.0.0.apk` / `.aab`에 그대로 남아 있으며 Play Console에는 등록하지 않았다.
