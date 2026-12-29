# 초간단독서기록 (Simple Reading Log)

책을 **읽는 중 / 완독 / 읽고 싶은 책**으로 정리하고, **1탭 완독 기록**과 **독서 타이머**로 남기는 가장 가벼운 안드로이드 독서기록 앱입니다.
로그인·회원가입·구독 없이 모든 책·메모·독서 시간을 **기기 내 SQLite 데이터베이스(`reading_log.db`)에만 영구 보관**합니다. CSV·JSON 백업과 복원은 무료입니다.

- 패키지명: `com.jootaanim.readinglog`
- 버전: `1.0.0` (versionCode 1)
- 최소 지원: Android 8.0 (API 26) / targetSdk 36
- 언어: 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 (10개 언어 + 영어 폴백)
- 광고: 하단 **Google AdMob 배너** (릴리스 앱 ID `ca-app-pub-4656291081553950~9545147943` · `banner_main` `ca-app-pub-4656291081553950/5561194574` / 디버그 빌드는 Google 공식 테스트 ID)
- **광고 제거 인앱 결제**: 더보기 맨 위의 **광고 제거** 카드에서 1회성 비소모성 상품 `remove_ads`(기본 표시가 ₩2,900, Play 연결 시 `formattedPrice` 실시간 사용)를 Google Play Billing(`billing-ktx:8.3.0`)으로 구매합니다. **구매 복원** 버튼과 앱 시작·복귀 시 `queryPurchasesAsync(INAPP)` 자동 복원을 지원하며, 승인되지 않은 구매는 `acknowledgePurchase`로 즉시 승인합니다. 구매가 확인되면 하단 배너 슬롯을 즉시 숨기고(높이 0) 기존 `AdView`를 `destroy`하며 재로드를 막고(`SharedPreferences("billing_prefs")` 캐시), **`광고 제거 완료 ✓`** 배지를 보여 줍니다. 환불·취소로 구매 내역이 사라진 것이 확인되면 광고를 다시 표시합니다. Play 스토어가 없는 에뮬레이터·Robolectric에서는 크래시 없이 안내 문구로 대체합니다. 결제 UI는 `res/values/bools.xml`의 `billing_enabled`로 분리합니다.
- 저장: 책·메모·독서 세션·설정은 **기기 내부에만 저장** — 계정·로그인·서버 없음

## 주요 기능

### 1) 책장 (`책장` 탭)
- 상태 필터 칩 **읽는 중 / 완독 / 읽고 싶은** (권수 표시), 검색(제목·저자·메모)
- **1탭 완독 기록**: 읽는 중인 책 카드의 `완독 기록` 버튼 한 번으로 완독 날짜 저장 + 총 페이지가 있으면 현재 페이지를 끝까지 채움
- 직접 입력(제목·저자·총 페이지·현재 페이지·상태·별점 ★1~5·표지 색상 8종·한줄평) — 외부 도서 DB 없이도 어떤 책이든 등록
- 책 상세 다이얼로그: 수정·상태 변경·별점·한줄평, **메모·인용구**(페이지 번호와 함께 추가·삭제), 삭제(확인)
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

### 4) 더보기 (`더보기` 탭 · 헤더 ⓘ)
- **광고 제거(인앱 결제)**: 가격 버튼·`구매 복원`·Google Play 결제 안내·상태 문구, 구매 후 `광고 제거 완료 ✓` 배지
- **백업·복원 (무료)**: `CSV 내보내기` · `JSON 백업` · `CSV 가져오기` · `JSON 복원` — 기기 파일 선택기(SAF)로 저장소 권한 없이 동작
  - CSV: UTF-8 BOM, 스프레드시트에서 열 수 있는 12열(`id,title,author,status,total_pages,current_page,rating,cover_color,started_at,finished_at,memo`)
  - JSON: `{"app":"reading-log","version":1, ... books, notes, sessions}` 전체 백업(복원 시 확인 후 현재 기록 교체)
- 언어(시스템 + 10개 언어, `attachBaseContext`로 즉시 적용), 테마(시스템·라이트·다크)
- `문의하기 · 앱 정보`(운영자 `psdus`, `psdus0331@gmail.com` 메일 열기/복사, 문의 페이지·개인정보처리방침 링크) — 헤더 우측 ⓘ 로 어디서나 열림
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
  MainActivity.kt       진입 Activity, 3단 레이아웃, 4탭, 타이머 코루틴(CancellationException 가드), 백업 SAF, 언어·테마, AdMob, 인앱 결제
  ShelfScreen.kt        책장 탭(필터·검색·카드·1탭 완독) + 책 추가/상세 다이얼로그 + 메모·인용구
  TimerScreen.kt        타이머 탭(오늘 읽은 시간·타이머 카드·책 선택·최근 기록)
  StatsScreen.kt        통계 탭(월별/연별·지표 선택·요약) + BarChartView
  MoreScreen.kt         더보기 탭(광고 제거·백업/복원·화면·안내) + 문의하기 다이얼로그
  ReadingModels.kt      Book·BookNote·ReadingSession·BookStatus·BookCovers·Readings(날짜/시간 형식)
  ReadingStore.kt       ReadingDatabase(SQLiteOpenHelper: books·notes·sessions) · SettingsStore
  ReadingStats.kt       월별·연별 통계 계산(순수 함수)
  BackupCodec.kt        CSV·JSON 백업/복원 변환기
  AdFreeStore.kt        광고 제거(remove_ads) 구매 상태 SharedPreferences 캐시
  BillingManager.kt     Google Play Billing 8.3.0 — 구매·복원·승인·실시간 가격 (Play 미연결/테스트 크래시 0건)
  Ui.kt                 디자인 헬퍼(둥근 카드·pill 버튼·findTagIn …)
app/src/test/java/com/jootaanim/readinglog/
  ReadingStoreTest.kt       SQLite CRUD·검색·정렬·1탭 완독·메모 cascade·세션·replaceAll·설정
  ReadingStatsTest.kt       월별/연별 권수·페이지·시간·버킷·연도 경계
  BackupCodecTest.kt        CSV 이스케이프/파싱·JSON 왕복·잘못된 파일 처리
  MainActivityTest.kt       3단 비겹침·4탭·책장(추가/완독/검색/필터/상세·메모/삭제)·타이머(취소 가드·저장)·통계·백업·문의·다크
  BrandingAndLocaleTest.kt  10개 언어 앱 이름·키 완전성·locales_config·브랜드 표기 0건·언어별 화면
  BillingTest.kt            광고 제거(remove_ads, ₩2,900) · Billing 8.3.0 API · 배너 숨김·복원·10개 언어 · DEX "8.3.0"/"7.1.1" 0건
  ScreenshotRenderTest.kt   1080×1920 스토어 스크린샷 5장 실제 렌더
tools/
  gen_strings.py            10개 언어 문자열 리소스 생성기(150키)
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

## 배포 정보 (v1.0.0)
- GitHub: https://github.com/jootaanim/reading-log · Actions CI(`android.yml`) + GitHub Pages(`/docs`)
- Pages: https://jootaanim.github.io/reading-log/ · [개인정보처리방침](https://jootaanim.github.io/reading-log/privacy-policy.html) · [문의하기](https://jootaanim.github.io/reading-log/contact.html)
- Drive `apps` 폴더: APK https://drive.google.com/file/d/1NyEFkOpvW6yFn_DkRMUYlPwztIjSfaAJ/view · AAB https://drive.google.com/file/d/1RoDrnH5fIW-NdKmRIflsGriCRJplTPlP/view
- MD5: APK `ad7e828be62b5b596510b5a7b7b0674a` · AAB `8b04bea70a243bd935b00f547ca60d85`
