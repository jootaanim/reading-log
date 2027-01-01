#!/usr/bin/env python3
"""초간단독서기록 Play Store 등록 문구 10개 언어 생성·검증 (JSON + MD)."""
import json
import os

OUT_DIR = "/workspace/downloads/reading-log-store-v1.0.0"
PRIVACY = "https://jootaanim.github.io/reading-log/privacy-policy.html"
CONTACT = "https://jootaanim.github.io/reading-log/contact.html"
LIMITS = {"title": 30, "short_description": 80, "full_description": 4000, "release_notes": 500}
BANNED = ["토스", "toss", "피클", "pickle"]

L = []


def add(locale, language, title, short, full, notes):
    L.append({
        "locale": locale, "language": language,
        "title": title.strip(), "short_description": short.strip(),
        "full_description": full.strip().replace("{privacy}", PRIVACY),
        "release_notes": notes.strip(),
    })


add("ko-KR", "ko", "초간단독서기록 - 독서노트, 독서기록 어플",
    "1탭 완독 기록과 독서 타이머. 독서기록 어플·독서노트·독서 기록장을 무료로.",
    """책을 읽는 중·완독·읽고 싶은 책으로 정리하고, 한 번 누르면 완독이 기록되는 가장 간단한 독서기록 어플 — 초간단독서기록입니다.

로그인도, 회원가입도, 구독도 없습니다. 모든 독서기록은 기기 안에만 안전하게 영구 보관되어 구독 만료로 데이터가 사라지는 일이 없습니다.

■ 1탭 완독 기록
• 읽는 중인 책에서 ‘완독 기록’ 버튼 한 번으로 완독 날짜가 저장됩니다
• 책장을 읽는 중 / 완독 / 읽고 싶은 책 세 가지로 나눠 관리
• 제목·저자·메모 검색과 상태 필터

■ 직접 입력하는 깔끔한 책장
• 제목, 저자, 총 페이지, 현재 페이지, 상태, 별점(★1~5), 표지 색상, 한줄평을 직접 입력
• 읽는 중인 책은 진행률(%)과 페이지 막대를 보여 줍니다
• 외부 서버나 도서 검색 DB가 없어도 어떤 책이든 3초 만에 등록됩니다

■ 독서 타이머
• 시작·일시정지·정지·저장으로 읽은 시간이 자동으로 쌓입니다
• 오늘 읽은 시간과 최근 독서 기록을 한눈에
• 앱을 잠시 벗어나도 읽은 시간을 잃지 않도록 자동 저장

■ 책별 메모와 인용구
• 마음에 남은 문장을 페이지 번호와 함께 기록
• 책마다 짧은 한줄평과 메모를 모아 둘 수 있습니다

■ 월별·연별 독서 통계
• 이번 달·올해의 완독 권수, 총 페이지, 독서 시간을 요약
• 최근 6개월·최근 5년을 완독 권수·총 페이지·독서 시간 막대 그래프로 보여 줍니다

■ 무료 CSV · JSON 백업과 복원
• CSV 내보내기: 책 목록을 스프레드시트로 열 수 있는 파일로 저장
• JSON 백업: 책·메모·독서 시간을 한 파일에 통째로 저장하고 그대로 복원
• CSV 가져오기로 다른 기록장의 책도 한 번에 추가

■ 편의 기능
• 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 10개 언어
• 라이트·다크·시스템 테마
• 헤더 ⓘ 버튼으로 어디서나 문의하기 · 앱 정보

■ 광고와 개인정보
• 전면광고·구독·자동결제가 없습니다. 하단에 Google AdMob 배너 광고만 표시합니다
• 모든 기록은 기기 내 SQLite에만 저장됩니다. 표지/ISBN 검색을 실행할 때만 검색어·ISBN이 공개 도서 서비스(Google Books, Open Library, Aladin, National Library of Korea)로 전송됩니다
• 개인정보처리방침: {privacy}
• 문의: psdus0331@gmail.com (운영자 psdus)

독서기록 어플, 독서노트, 독서 기록장을 찾고 있다면 가장 가볍고 빠른 초간단독서기록으로 시작해 보세요.""",
    "초간단독서기록 v1.0.2 — 책 추가가 쉬워졌어요! 📷 표지 사진을 찍거나 앨범에서 고르면 표지 글자를 읽어 인터넷에서 책 정보(제목·저자·출판사·페이지·ISBN·소개)를 찾아 채워 줍니다. 바코드(ISBN)를 스캔해도 책 정보와 공식 표지를 자동으로 불러옵니다. 서재 카드에 책 표지 사진이 표시됩니다.")

add("en-US", "en", "Simple Reading Log - Book Log",
    "1-tap finish, timer, notes, stats, free backup.",
    """Simple Reading Log is the lightest way to keep a reading log on Android: organize books as Reading, Finished, or Want to read, and finish a book with a single tap.

No login, no account, no subscription. Every book, note and reading session is stored only on your device in a local SQLite database, so your records never disappear when a subscription ends.

■ 1-tap finish
• Tap Mark finished once to record the finish date
• Three shelves: Reading, Finished, Want to read
• Search by title, author, or memo, with status filters

■ Clean manual entry
• Title, author, total pages, current page, status, rating (★1-5), cover color, short review
• Reading books show a progress bar and percentage
• No book database or server needed — add any book in seconds

■ Reading timer
• Start, pause, stop & save: reading time accumulates automatically
• See today’s reading time and recent sessions
• Saves automatically when you leave the app so no time is lost

■ Notes & quotes
• Keep short notes and favorite quotes with optional page numbers
• A short review for every book

■ Monthly & yearly reading stats
• Summary of books finished, pages and reading time for this month or this year
• Bar charts for the last 6 months and last 5 years by books, pages, or reading time

■ Free CSV / JSON backup & restore
• Export CSV: open your books in any spreadsheet app
• Export JSON backup: all books, notes and reading time in one file, restored exactly
• Import CSV to add books from another log

■ Extras
• 10 languages: Korean, English, Japanese, Traditional Chinese, Spanish, Portuguese (Brazil), German, French, Indonesian, Vietnamese
• Light, dark, and system theme
• Contact & app info from the ⓘ button in the header

■ Ads & privacy
• No full-screen ads, no subscription, no auto-renewal. Only a bottom Google AdMob banner
• Everything is stored only on this device. Only when you run a cover or ISBN search is the search term or ISBN sent to public book services (Google Books, Open Library, Aladin, National Library of Korea)
• Privacy policy: {privacy}
• Contact: psdus0331@gmail.com (operator psdus)

If you were looking for a simple reading log, reading note or book log app, start with Simple Reading Log.""",
    "Simple Reading Log v1.0.2 — Adding books is now easier! 📷 Take a cover photo or pick one from your album and the app reads the cover text to find the book online (title, author, publisher, pages, ISBN, description). Scan the barcode (ISBN) to load book info and the official cover automatically. Covers now show on your bookshelf.")

add("ja-JP", "ja", "シンプル読書記録 - 読書ノート・管理",
    "ワンタップ読了記録、読書タイマー、メモ、統計、無料バックアップ。",
    """読書中・読了・読みたい本の3つに整理し、ワンタップで読了を記録できる一番シンプルな読書記録アプリ — シンプル読書記録です。

ログインも会員登録もサブスクもありません。すべての読書記録は端末内のSQLiteデータベースにのみ保存され、サブスク終了でデータが消えることはありません。

■ ワンタップ読了記録
• 読書中の本の「読了にする」を押すだけで読了日を記録
• 本棚は 読書中 / 読了 / 読みたい本 の3つ
• タイトル・著者・メモの検索と状態フィルター

■ シンプルな手入力
• タイトル、著者、総ページ数、現在のページ、状態、評価（★1〜5）、表紙カラー、ひとことメモ
• 読書中の本は進捗（％）バーを表示
• 外部の書籍DBやサーバーがなくても、どの本でもすぐ登録

■ 読書タイマー
• 開始・一時停止・停止して保存で読書時間を自動記録
• 今日の読書時間と最近の記録を表示
• アプリを離れても時間が失われないよう自動保存

■ 本ごとのメモ・引用
• 心に残った一文をページ番号と一緒に記録
• 本ごとのひとことメモ

■ 月別・年別の読書統計
• 今月・今年の読了冊数、ページ数、読書時間をまとめて表示
• 直近6か月・直近5年を読了冊数・ページ数・読書時間の棒グラフで表示

■ 無料のCSV・JSONバックアップ／復元
• CSV書き出し：表計算ソフトで開けるファイルに保存
• JSONバックアップ：本・メモ・読書時間を1ファイルに保存し、そのまま復元
• CSV読み込みで他の記録の本もまとめて追加

■ 便利な機能
• 韓国語・英語・日本語・繁体字中国語・スペイン語・ポルトガル語（ブラジル）・ドイツ語・フランス語・インドネシア語・ベトナム語の10言語
• ライト・ダーク・システムテーマ
• ヘッダーのⓘボタンからいつでもお問い合わせ・アプリ情報

■ 広告とプライバシー
• 全画面広告・サブスク・自動更新はありません。下部にGoogle AdMobバナー広告のみ表示します
• 記録は端末内にのみ保存されます。表紙・ISBN検索を実行したときだけ、検索語・ISBNが公開書籍サービス（Google Books、Open Library）に送信されます
• プライバシーポリシー: {privacy}
• お問い合わせ: psdus0331@gmail.com（運営者 psdus）""",
    "シンプル読書記録 v1.0.2 — 本の追加がもっと簡単に！📷 表紙を撮影またはアルバムから選ぶと、表紙の文字を読んでネット上の書籍情報（書名・著者・出版社・ページ数・ISBN・紹介）を自動入力します。バーコード(ISBN)をスキャンしても書籍情報と公式表紙を自動で読み込みます。本棚に表紙写真が表示されます。")

add("zh-TW", "zh-TW", "簡易閱讀紀錄 - 閱讀記錄與筆記",
    "一鍵完讀紀錄、閱讀計時、筆記、統計與免費備份。",
    """簡易閱讀紀錄是記錄閱讀最輕鬆的方式：把書分成閱讀中、已讀完、想讀，按一下就能記錄完讀日期。

不需要登入、帳號或訂閱。所有書籍、筆記與閱讀時間都只儲存在裝置內的 SQLite 資料庫，不會因訂閱到期而消失。

■ 一鍵完讀紀錄
• 在閱讀中的書按「標記完讀」即可記錄完讀日期
• 書櫃分為 閱讀中 / 已讀完 / 想讀 三類
• 可依書名、作者、備註搜尋並依狀態篩選

■ 簡潔的手動輸入
• 書名、作者、總頁數、目前頁數、狀態、評分（★1〜5）、封面顏色、短評
• 閱讀中的書顯示進度條與百分比
• 不需外部書籍資料庫或伺服器，任何書都能快速加入

■ 閱讀計時器
• 開始、暫停、停止並儲存，閱讀時間自動累積
• 顯示今日閱讀時間與最近紀錄
• 離開應用程式時自動儲存，時間不會消失

■ 每本書的備註與金句
• 將喜歡的句子連同頁碼一起記錄
• 每本書可寫短評與備註

■ 按月／按年閱讀統計
• 本月／今年完讀本數、頁數、閱讀時間摘要
• 以長條圖顯示最近 6 個月／最近 5 年的完讀本數、頁數、閱讀時間

■ 免費 CSV／JSON 備份與還原
• 匯出 CSV：存成可用試算表開啟的檔案
• 匯出 JSON 備份：書籍、筆記、閱讀時間完整存成一個檔案並可原樣還原
• 匯入 CSV：把其他紀錄的書籍一次加入

■ 其他功能
• 10 種語言：韓文、英文、日文、繁體中文、西班牙文、葡萄牙文（巴西）、德文、法文、印尼文、越南文
• 淺色、深色與系統主題
• 隨時可從標題列的 ⓘ 開啟聯絡我們與應用資訊

■ 廣告與隱私
• 沒有全螢幕廣告、訂閱或自動續訂，僅在底部顯示 Google AdMob 橫幅廣告
• 所有紀錄只儲存在本裝置。只有執行封面或 ISBN 搜尋時，搜尋字詞或 ISBN 才會傳送到公開書籍服務（Google Books、Open Library）
• 隱私權政策：{privacy}
• 聯絡我們：psdus0331@gmail.com（營運者 psdus）""",
    "簡易閱讀紀錄 v1.0.2 — 新增書籍更輕鬆了！📷 拍攝封面或從相簿選擇，應用程式會讀取封面文字並上網尋找書籍資訊（書名、作者、出版社、頁數、ISBN、簡介）自動填入。掃描條碼(ISBN)也能自動載入書籍資訊與官方封面。書櫃卡片會顯示封面照片。")

add("es-ES", "es", "Registro de Lectura Simple",
    "1 toque para terminar, cronómetro y backup gratis.",
    """Registro de Lectura Simple es la forma más ligera de llevar tu registro de lectura en Android: organiza tus libros en Leyendo, Terminados y Por leer, y termina un libro con un solo toque.

Sin inicio de sesión, sin cuenta y sin suscripción. Todos los libros, notas y sesiones de lectura se guardan solo en tu dispositivo, en una base de datos SQLite local, así que tus registros nunca desaparecen al vencer una suscripción.

■ Fin en 1 toque
• Pulsa «Marcar terminado» una vez para guardar la fecha de fin
• Tres estantes: Leyendo, Terminados, Por leer
• Busca por título, autor o nota y filtra por estado

■ Registro manual y limpio
• Título, autor, páginas totales, página actual, estado, valoración (★1-5), color de portada y reseña corta
• Los libros en lectura muestran barra de progreso y porcentaje
• No necesita base de datos de libros ni servidor: añade cualquier libro en segundos

■ Temporizador de lectura
• Iniciar, pausar, detener y guardar: el tiempo de lectura se acumula automáticamente
• Mira el tiempo de lectura de hoy y las sesiones recientes
• Se guarda solo al salir de la app para no perder tiempo

■ Notas y citas por libro
• Guarda frases favoritas con el número de página
• Una reseña corta para cada libro

■ Estadísticas mensuales y anuales
• Resumen de libros terminados, páginas y tiempo de lectura de este mes o año
• Gráficos de barras de los últimos 6 meses y 5 años por libros, páginas o tiempo

■ Copia y restauración CSV / JSON gratis
• Exportar CSV: guarda tus libros en un archivo para hojas de cálculo
• Copia JSON: todos los libros, notas y tiempo de lectura en un solo archivo, restaurado tal cual
• Importar CSV para añadir libros de otro registro

■ Extras
• 10 idiomas: coreano, inglés, japonés, chino tradicional, español, portugués (Brasil), alemán, francés, indonesio y vietnamita
• Tema claro, oscuro y del sistema
• Contacto e información de la app desde el botón ⓘ de la cabecera

■ Anuncios y privacidad
• Sin anuncios a pantalla completa, suscripción ni renovación automática. Solo un banner de Google AdMob abajo
• Todo se guarda solo en este dispositivo. Solo al buscar por portada o ISBN se envía el término o el ISBN a servicios públicos de libros (Google Books, Open Library, Aladin, National Library of Korea)
• Política de privacidad: {privacy}
• Contacto: psdus0331@gmail.com (operador psdus)""",
    "Registro de Lectura Simple v1.0.2 — ¡Añadir libros es más fácil! 📷 Toma una foto de la portada o elígela del álbum y la app lee el texto para buscar el libro en internet (título, autor, editorial, páginas, ISBN, sinopsis). Escanea el código (ISBN) para cargar los datos y la portada oficial. Las portadas se muestran en la estantería.")

add("pt-BR", "pt-BR", "Registro de Leitura Simples",
    "1 toque para concluir, cronômetro e backup grátis.",
    """Registro de Leitura Simples é a forma mais leve de manter seu registro de leitura no Android: organize os livros em Lendo, Concluídos e Quero ler, e conclua um livro com um único toque.

Sem login, sem conta e sem assinatura. Todos os livros, notas e sessões de leitura ficam apenas no seu aparelho, em um banco SQLite local — seus registros nunca somem quando uma assinatura expira.

■ Conclusão em 1 toque
• Toque em "Marcar concluído" uma vez para salvar a data de conclusão
• Três estantes: Lendo, Concluídos, Quero ler
• Busque por título, autor ou nota e filtre por status

■ Cadastro manual e limpo
• Título, autor, total de páginas, página atual, status, avaliação (★1-5), cor da capa e resenha curta
• Livros em leitura mostram barra de progresso e porcentagem
• Sem banco de dados de livros nem servidor: adicione qualquer livro em segundos

■ Cronômetro de leitura
• Iniciar, pausar, parar e salvar: o tempo de leitura acumula automaticamente
• Veja o tempo de leitura de hoje e as sessões recentes
• Salva automaticamente ao sair do app para não perder tempo

■ Notas e citações por livro
• Guarde frases favoritas com o número da página
• Uma resenha curta para cada livro

■ Estatísticas mensais e anuais
• Resumo de livros concluídos, páginas e tempo de leitura do mês ou do ano
• Gráficos de barras dos últimos 6 meses e 5 anos por livros, páginas ou tempo

■ Backup e restauração CSV / JSON grátis
• Exportar CSV: salve seus livros em um arquivo para planilhas
• Backup JSON: todos os livros, notas e tempo de leitura em um arquivo, restaurado do mesmo jeito
• Importar CSV para adicionar livros de outro registro

■ Extras
• 10 idiomas: coreano, inglês, japonês, chinês tradicional, espanhol, português (Brasil), alemão, francês, indonésio e vietnamita
• Tema claro, escuro e do sistema
• Contato e informações do app pelo botão ⓘ no cabeçalho

■ Anúncios e privacidade
• Sem anúncios em tela cheia, assinatura ou renovação automática. Só um banner do Google AdMob na parte inferior
• Tudo fica só neste aparelho. Só ao buscar por capa ou ISBN o termo ou ISBN é enviado a serviços públicos de livros (Google Books, Open Library, Aladin, National Library of Korea)
• Política de privacidade: {privacy}
• Contato: psdus0331@gmail.com (operador psdus)""",
    "Registro de Leitura Simples v1.0.2 — Adicionar livros ficou mais fácil! 📷 Tire uma foto da capa ou escolha no álbum e o app lê o texto para buscar o livro na internet (título, autor, editora, páginas, ISBN, descrição). Leia o código (ISBN) para carregar os dados e a capa oficial. As capas aparecem no estante.")

add("de-DE", "de", "Einfaches Lesetagebuch",
    "1-Tipp-Fertiglesen, Lesetimer, Statistik, Backup gratis.",
    """Einfaches Lesetagebuch ist der leichteste Weg, ein Lesetagebuch auf Android zu führen: Ordnen Sie Bücher in Am Lesen, Gelesen und Leseliste und markieren Sie ein Buch mit einem Fingertipp als gelesen.

Kein Login, kein Konto, kein Abo. Alle Bücher, Notizen und Lesezeiten werden nur auf dem Gerät in einer lokalen SQLite-Datenbank gespeichert – Ihre Einträge verschwinden nie, wenn ein Abo endet.

■ Gelesen mit 1 Tipp
• Einmal auf „Als gelesen markieren“ tippen und das Fertigstellungsdatum wird gespeichert
• Drei Regale: Am Lesen, Gelesen, Leseliste
• Suche nach Titel, Autor oder Notiz und Statusfilter

■ Saubere manuelle Eingabe
• Titel, Autor, Seiten gesamt, aktuelle Seite, Status, Bewertung (★1–5), Coverfarbe und Kurznotiz
• Bücher am Lesen zeigen Fortschrittsbalken und Prozent
• Keine Buchdatenbank und kein Server nötig – jedes Buch in Sekunden hinzufügen

■ Lesetimer
• Start, Pause, Stoppen & speichern: Lesezeit wird automatisch erfasst
• Heutige Lesezeit und letzte Sitzungen im Blick
• Wird beim Verlassen der App automatisch gespeichert

■ Notizen & Zitate pro Buch
• Lieblingssätze mit Seitenzahl festhalten
• Eine Kurznotiz zu jedem Buch

■ Monatliche & jährliche Statistik
• Zusammenfassung von gelesenen Büchern, Seiten und Lesezeit für Monat oder Jahr
• Balkendiagramme für die letzten 6 Monate und 5 Jahre nach Büchern, Seiten oder Zeit

■ Kostenloses CSV-/JSON-Backup & Wiederherstellung
• CSV exportieren: Bücher als Datei für Tabellenprogramme speichern
• JSON-Backup: alle Bücher, Notizen und Lesezeiten in einer Datei, exakt wiederherstellbar
• CSV importieren, um Bücher aus einem anderen Tagebuch hinzuzufügen

■ Extras
• 10 Sprachen: Koreanisch, Englisch, Japanisch, Traditionelles Chinesisch, Spanisch, Portugiesisch (Brasilien), Deutsch, Französisch, Indonesisch, Vietnamesisch
• Hell-, Dunkel- und Systemdesign
• Kontakt & App-Info über ⓘ in der Kopfzeile

■ Werbung & Datenschutz
• Keine Vollbildwerbung, kein Abo, keine automatische Verlängerung. Nur ein Google-AdMob-Banner unten
• Alles bleibt nur auf diesem Gerät. Nur bei einer Cover- oder ISBN-Suche werden Suchbegriff oder ISBN an öffentliche Buchdienste (Google Books, Open Library, Aladin, National Library of Korea) gesendet
• Datenschutzerklärung: {privacy}
• Kontakt: psdus0331@gmail.com (Betreiber psdus)""",
    "Einfaches Lesetagebuch v1.0.2 – Bücher hinzufügen war noch nie so einfach! 📷 Cover fotografieren oder aus dem Album wählen und die App liest den Text, um Buchinfos online zu finden (Titel, Autor, Verlag, Seiten, ISBN, Beschreibung). ISBN-Barcode scannen lädt Buchinfos und offizielles Cover automatisch. Cover erscheinen im Bücherregal.")

add("fr-FR", "fr", "Journal de Lecture Simple",
    "1 tap pour finir, minuteur, stats, sauvegarde gratuite.",
    """Journal de Lecture Simple est le moyen le plus léger de tenir un journal de lecture sur Android : classez vos livres en En cours, Terminés et À lire, et terminez un livre d’un seul tap.

Sans compte, sans connexion et sans abonnement. Tous les livres, notes et temps de lecture sont stockés uniquement sur l’appareil, dans une base SQLite locale : vos données ne disparaissent jamais à la fin d’un abonnement.

■ Fin en 1 tap
• Appuyez une fois sur « Marquer terminé » pour enregistrer la date de fin
• Trois étagères : En cours, Terminés, À lire
• Recherche par titre, auteur ou note et filtres par statut

■ Saisie manuelle soignée
• Titre, auteur, pages totales, page actuelle, statut, note (★1-5), couleur de couverture et avis court
• Les livres en cours affichent une barre de progression et un pourcentage
• Aucune base de livres ni serveur nécessaire : ajoutez n’importe quel livre en quelques secondes

■ Minuteur de lecture
• Démarrer, pause, arrêter et enregistrer : le temps de lecture s’additionne automatiquement
• Temps de lecture du jour et séances récentes
• Enregistrement automatique à la sortie de l’app pour ne rien perdre

■ Notes et citations par livre
• Gardez vos phrases préférées avec le numéro de page
• Un avis court pour chaque livre

■ Statistiques mensuelles et annuelles
• Résumé des livres terminés, pages et temps de lecture du mois ou de l’année
• Graphiques en barres des 6 derniers mois et des 5 dernières années par livres, pages ou temps

■ Sauvegarde et restauration CSV / JSON gratuites
• Exporter en CSV : enregistrez vos livres pour un tableur
• Sauvegarde JSON : livres, notes et temps de lecture dans un seul fichier, restauration à l’identique
• Importer un CSV pour ajouter les livres d’un autre journal

■ Extras
• 10 langues : coréen, anglais, japonais, chinois traditionnel, espagnol, portugais (Brésil), allemand, français, indonésien, vietnamien
• Thème clair, sombre et système
• Contact et infos de l’app depuis le bouton ⓘ de l’en-tête

■ Pubs et confidentialité
• Aucune pub plein écran, aucun abonnement, aucun renouvellement automatique. Seule une bannière Google AdMob en bas
• Tout reste sur cet appareil. Seule une recherche par couverture ou ISBN envoie le terme ou l’ISBN à des services publics de livres (Google Books, Open Library, Aladin, National Library of Korea)
• Politique de confidentialité : {privacy}
• Contact : psdus0331@gmail.com (exploitant psdus)""",
    "Journal de Lecture Simple v1.0.2 — Ajouter un livre devient plus simple ! 📷 Prenez la couverture en photo ou choisissez-la dans l’album : l’app lit le texte et cherche le livre en ligne (titre, auteur, éditeur, pages, ISBN, résumé). Scannez le code-barres (ISBN) pour charger les infos et la couverture officielle. Les couvertures s’affichent dans la bibliothèque.")

add("id-ID", "id", "Catatan Baca Sederhana",
    "1 ketuk selesai, timer, statistik, cadangan gratis.",
    """Catatan Baca Sederhana adalah cara paling ringan mencatat bacaan di Android: atur buku menjadi Sedang Dibaca, Selesai, dan Ingin Dibaca, lalu tandai selesai dengan satu ketukan.

Tanpa login, akun, atau langganan. Semua buku, catatan, dan waktu baca disimpan hanya di perangkat dalam basis data SQLite lokal, sehingga catatan tidak pernah hilang saat langganan berakhir.

■ Selesai 1 ketuk
• Ketuk “Tandai selesai” sekali untuk menyimpan tanggal selesai
• Tiga rak: Sedang Dibaca, Selesai, Ingin Dibaca
• Cari berdasarkan judul, penulis, atau catatan dan filter status

■ Input manual yang rapi
• Judul, penulis, total halaman, halaman saat ini, status, penilaian (★1-5), warna sampul, ulasan singkat
• Buku yang sedang dibaca menampilkan bilah kemajuan dan persentase
• Tanpa database buku atau server: tambahkan buku apa pun dalam hitungan detik

■ Pengatur waktu baca
• Mulai, jeda, berhenti & simpan: waktu baca tercatat otomatis
• Lihat waktu baca hari ini dan sesi terbaru
• Tersimpan otomatis saat keluar aplikasi agar waktu tidak hilang

■ Catatan & kutipan per buku
• Simpan kalimat favorit beserta nomor halaman
• Ulasan singkat untuk setiap buku

■ Statistik bulanan & tahunan
• Ringkasan buku selesai, halaman, dan waktu baca bulan ini atau tahun ini
• Grafik batang 6 bulan terakhir dan 5 tahun terakhir per buku, halaman, atau waktu

■ Cadangan & pemulihan CSV / JSON gratis
• Ekspor CSV: simpan daftar buku sebagai file untuk spreadsheet
• Cadangan JSON: semua buku, catatan, dan waktu baca dalam satu file dan dipulihkan apa adanya
• Impor CSV untuk menambah buku dari catatan lain

■ Ekstra
• 10 bahasa: Korea, Inggris, Jepang, Mandarin Tradisional, Spanyol, Portugis (Brasil), Jerman, Prancis, Indonesia, Vietnam
• Tema terang, gelap, dan sistem
• Kontak & info aplikasi dari tombol ⓘ di header

■ Iklan & privasi
• Tanpa iklan layar penuh, langganan, atau perpanjangan otomatis. Hanya banner Google AdMob di bawah
• Semua tersimpan hanya di perangkat ini. Hanya saat mencari lewat sampul atau ISBN, kata kunci atau ISBN dikirim ke layanan buku publik (Google Books, Open Library, Aladin, National Library of Korea)
• Kebijakan Privasi: {privacy}
• Kontak: psdus0331@gmail.com (operator psdus)""",
    "Catatan Baca Sederhana v1.0.2 — Menambah buku kini lebih mudah! 📷 Ambil foto sampul atau pilih dari album dan aplikasi membaca teksnya untuk mencari buku di internet (judul, penulis, penerbit, halaman, ISBN, sinopsis). Pindai barcode (ISBN) untuk memuat info buku dan sampul resmi otomatis. Sampul tampil di rak buku.")

add("vi-VN", "vi", "Sổ Đọc Sách Đơn Giản",
    "Xong 1 chạm, đồng hồ đọc, ghi chú, thống kê, sao lưu miễn phí.",
    """Sổ Đọc Sách Đơn Giản là cách nhẹ nhàng nhất để ghi chép việc đọc trên Android: sắp xếp sách thành Đang đọc, Đã đọc xong và Muốn đọc, và đánh dấu xong chỉ với một lần chạm.

Không cần đăng nhập, tài khoản hay đăng ký. Mọi sách, ghi chú và thời gian đọc chỉ được lưu trên thiết bị trong cơ sở dữ liệu SQLite cục bộ, nên dữ liệu không bao giờ mất khi gói đăng ký hết hạn.

■ Đánh dấu xong 1 chạm
• Nhấn “Đánh dấu xong” một lần để lưu ngày đọc xong
• Ba kệ: Đang đọc, Đã đọc xong, Muốn đọc
• Tìm theo tên sách, tác giả hoặc ghi chú và lọc theo trạng thái

■ Nhập tay gọn gàng
• Tên sách, tác giả, tổng số trang, trang hiện tại, trạng thái, đánh giá (★1-5), màu bìa, nhận xét ngắn
• Sách đang đọc hiển thị thanh tiến độ và phần trăm
• Không cần cơ sở dữ liệu sách hay máy chủ: thêm bất kỳ sách nào trong vài giây

■ Đồng hồ đọc
• Bắt đầu, tạm dừng, dừng & lưu: thời gian đọc tự động cộng dồn
• Xem thời gian đọc hôm nay và các phiên gần đây
• Tự động lưu khi rời ứng dụng để không mất thời gian

■ Ghi chú & trích dẫn theo sách
• Lưu câu yêu thích kèm số trang
• Nhận xét ngắn cho từng cuốn sách

■ Thống kê theo tháng & năm
• Tóm tắt sách đã xong, số trang và thời gian đọc của tháng hoặc năm nay
• Biểu đồ cột 6 tháng gần đây và 5 năm gần đây theo sách, trang hoặc thời gian

■ Sao lưu & khôi phục CSV / JSON miễn phí
• Xuất CSV: lưu danh sách sách thành tệp mở được bằng bảng tính
• Sao lưu JSON: toàn bộ sách, ghi chú và thời gian đọc trong một tệp, khôi phục nguyên vẹn
• Nhập CSV để thêm sách từ sổ khác

■ Tiện ích
• 10 ngôn ngữ: Hàn, Anh, Nhật, Hán phồn thể, Tây Ban Nha, Bồ Đào Nha (Brazil), Đức, Pháp, Indonesia, Việt
• Giao diện sáng, tối và theo hệ thống
• Liên hệ & thông tin ứng dụng từ nút ⓘ trên đầu trang

■ Quảng cáo & quyền riêng tư
• Không quảng cáo toàn màn hình, không đăng ký, không tự động gia hạn. Chỉ có biểu ngữ Google AdMob ở dưới cùng
• Mọi thứ chỉ lưu trên thiết bị này. Chỉ khi tìm bằng ảnh bìa hoặc ISBN, từ khóa hoặc ISBN mới được gửi đến dịch vụ sách công khai (Google Books, Open Library, Aladin, National Library of Korea)
• Chính sách quyền riêng tư: {privacy}
• Liên hệ: psdus0331@gmail.com (người vận hành psdus)""",
    "Sổ Đọc Sách Đơn Giản v1.0.2 — Thêm sách dễ dàng hơn! 📷 Chụp ảnh bìa hoặc chọn từ thư viện, ứng dụng đọc chữ trên bìa để tìm thông tin sách trên mạng (tên, tác giả, nhà xuất bản, số trang, ISBN, giới thiệu). Quét mã vạch (ISBN) để tự tải thông tin và ảnh bìa chính thức. Ảnh bìa hiện trên giá sách.")


def main():
    errors = []
    for x in L:
        for k, lim in LIMITS.items():
            if len(x[k]) > lim:
                errors.append(f"{x['locale']} {k} too long: {len(x[k])} > {lim}")
            if len(x[k]) == 0:
                errors.append(f"{x['locale']} {k} empty")
        for k in ("title", "short_description", "full_description", "release_notes"):
            for b in BANNED:
                if b in x[k].lower():
                    errors.append(f"{x['locale']} {k} has banned word: {b}")
    if len(L) != 10:
        errors.append(f"expected 10 locales, got {len(L)}")
    if errors:
        raise SystemExit("VALIDATION FAILED:\n" + "\n".join(errors))

    os.makedirs(OUT_DIR, exist_ok=True)
    doc = {
        "app": "초간단독서기록 (Simple Reading Log)",
        "package": "com.jootaanim.readinglog",
        "version_name": "1.0.2",
        "version_code": 3,
        "generated_on": "2027-01-01",
        "primary_language": "ko-KR",
        "privacy_policy_url": PRIVACY,
        "contact_page_url": CONTACT,
        "contact_email": "psdus0331@gmail.com",
        "limits": LIMITS,
        "supported_locales": [x["locale"] for x in L],
        "listings": L,
    }
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)

    md = ["# 초간단독서기록 v1.0.2 — Play Store 등록 문구 (10개 언어)", ""]
    md.append("- 패키지명: `com.jootaanim.readinglog` · 버전 `1.0.2` (versionCode 3)")
    md.append(f"- 개인정보처리방침: {PRIVACY}")
    md.append(f"- 문의 페이지: {CONTACT}")
    md.append("- 문의: psdus0331@gmail.com")
    md.append("")
    for x in L:
        md.append(f"## {x['locale']} ({x['language']})")
        md.append("")
        md.append(f"**제목** ({len(x['title'])}/30): {x['title']}")
        md.append("")
        md.append(f"**간단 설명** ({len(x['short_description'])}/80): {x['short_description']}")
        md.append("")
        md.append(f"**출시 노트** ({len(x['release_notes'])}/500): {x['release_notes']}")
        md.append("")
        md.append(f"**전체 설명** ({len(x['full_description'])}/4000):")
        md.append("")
        md.append("```")
        md.append(x["full_description"])
        md.append("```")
        md.append("")
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(md))

    for x in L:
        print(x["locale"], "title", len(x["title"]), "short", len(x["short_description"]),
              "full", len(x["full_description"]), "notes", len(x["release_notes"]))
    print("OK ->", OUT_DIR)


if __name__ == "__main__":
    main()
