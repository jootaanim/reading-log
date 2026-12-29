#!/usr/bin/env python3
"""초간단독서기록 문자열 리소스 10개 언어 생성기.

기본(values/, 영어) + values-ko / ja / zh-rTW / es / pt-rBR / de / fr / in / vi.
실행: python3 tools/gen_strings.py
"""
import os
from xml.sax.saxutils import escape

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

ADMOB_BANNER_UNIT_ID = "ca-app-pub-4656291081553950/5561194574"
PRIVACY_URL = "https://jootaanim.github.io/reading-log/privacy-policy.html"
CONTACT_URL = "https://jootaanim.github.io/reading-log/contact.html"
VERSION_LABEL = "v1.0.0"

LANGS = [
    ("values", "en"),
    ("values-ko", "ko"),
    ("values-ja", "ja"),
    ("values-zh-rTW", "zh-TW"),
    ("values-es", "es"),
    ("values-pt-rBR", "pt-BR"),
    ("values-de", "de"),
    ("values-fr", "fr"),
    ("values-in", "id"),
    ("values-vi", "vi"),
]

# key || en || ko || ja || zh-TW || es || pt-BR || de || fr || id || vi
RAW = r"""
app_name || Simple Reading Log || 초간단독서기록 || シンプル読書記録 || 簡易閱讀紀錄 || Registro de Lectura Simple || Registro de Leitura Simples || Einfaches Lesetagebuch || Journal de Lecture Simple || Catatan Baca Sederhana || Sổ Đọc Sách Đơn Giản
header_tagline || 1-tap finish, reading timer · no full-screen ads or subscription || 전면광고·구독 없이, 1탭 완독 기록과 독서 타이머 || 全画面広告・サブスクなし、ワンタップ読了記録と読書タイマー || 無全螢幕廣告與訂閱，一鍵完讀紀錄與閱讀計時 || Sin anuncios a pantalla completa ni suscripción: finaliza con 1 toque y cronómetro de lectura || Sem anúncios em tela cheia nem assinatura: conclua com 1 toque e cronômetro de leitura || Keine Vollbildwerbung, kein Abo – 1-Tipp-Fertiglesen und Lesetimer || Sans pub plein écran ni abonnement : fin en 1 tap et minuteur de lecture || Tanpa iklan layar penuh atau langganan: selesai 1 ketuk dan pengatur waktu baca || Không quảng cáo toàn màn hình, không đăng ký: đánh dấu xong 1 chạm và đồng hồ đọc
header_info_desc || Contact & app info || 문의하기 · 앱 정보 || お問い合わせ・アプリ情報 || 聯絡我們・應用資訊 || Contacto e información || Contato e informações || Kontakt & App-Info || Contact et infos || Kontak & info aplikasi || Liên hệ & thông tin
tab_shelf || Bookshelf || 책장 || 本棚 || 書櫃 || Estantería || Estante || Bücherregal || Bibliothèque || Rak Buku || Giá sách
tab_timer || Timer || 타이머 || タイマー || 計時 || Temporizador || Cronômetro || Timer || Minuteur || Pengatur Waktu || Hẹn giờ
tab_stats || Stats || 통계 || 統計 || 統計 || Estadísticas || Estatísticas || Statistik || Statistiques || Statistik || Thống kê
tab_more || More || 더보기 || その他 || 更多 || Más || Mais || Mehr || Plus || Lainnya || Thêm
filter_reading || Reading || 읽는 중 || 読書中 || 閱讀中 || Leyendo || Lendo || Am Lesen || En cours || Sedang Dibaca || Đang đọc
filter_done || Finished || 완독 || 読了 || 已讀完 || Terminados || Concluídos || Gelesen || Terminés || Selesai || Đã đọc xong
filter_wish || Want to read || 읽고 싶은 || 読みたい || 想讀 || Por leer || Quero ler || Leseliste || À lire || Ingin Dibaca || Muốn đọc
shelf_search_hint || Search title, author, memo || 제목·저자·메모 검색 || タイトル・著者・メモを検索 || 搜尋書名、作者、備註 || Buscar título, autor, nota || Buscar título, autor, nota || Titel, Autor, Notiz suchen || Rechercher titre, auteur, note || Cari judul, penulis, catatan || Tìm tên sách, tác giả, ghi chú
btn_add_book || + Add book || + 책 추가 || + 書籍を追加 || + 新增書籍 || + Añadir libro || + Adicionar livro || + Buch hinzufügen || + Ajouter un livre || + Tambah buku || + Thêm sách
shelf_empty_title || No books yet || 아직 책이 없어요 || まだ本がありません || 還沒有書籍 || Aún no hay libros || Ainda não há livros || Noch keine Bücher || Aucun livre pour l’instant || Belum ada buku || Chưa có sách nào
shelf_empty_sub || Add your first book and start your reading log || 첫 책을 추가하고 독서기록을 시작해 보세요 || 最初の本を追加して読書記録を始めましょう || 新增第一本書，開始你的閱讀紀錄 || Añade tu primer libro y empieza tu registro de lectura || Adicione seu primeiro livro e comece seu registro de leitura || Fügen Sie Ihr erstes Buch hinzu und starten Sie Ihr Lesetagebuch || Ajoutez votre premier livre et commencez votre journal de lecture || Tambahkan buku pertama Anda dan mulai catatan baca || Thêm cuốn sách đầu tiên và bắt đầu ghi chép đọc
shelf_empty_search || No matching books || 검색 결과가 없어요 || 該当する本がありません || 沒有符合的書籍 || No hay libros que coincidan || Nenhum livro encontrado || Keine passenden Bücher || Aucun livre correspondant || Tidak ada buku yang cocok || Không tìm thấy sách phù hợp
book_pages_progress || %1$d / %2$d pages · %3$d%% || %1$d / %2$d쪽 · %3$d%% || %1$d / %2$dページ · %3$d%% || %1$d / %2$d 頁 · %3$d%% || %1$d / %2$d páginas · %3$d%% || %1$d / %2$d páginas · %3$d%% || %1$d / %2$d Seiten · %3$d%% || %1$d / %2$d pages · %3$d%% || %1$d / %2$d halaman · %3$d%% || %1$d / %2$d trang · %3$d%%
book_done_date || Finished %1$s || %1$s 완독 || %1$s 読了 || %1$s 完讀 || Terminado el %1$s || Concluído em %1$s || Gelesen am %1$s || Terminé le %1$s || Selesai %1$s || Đọc xong %1$s
book_pages_short || %1$d pages || %1$d쪽 || %1$dページ || %1$d 頁 || %1$d págs. || %1$d págs. || %1$d S. || %1$d p. || %1$d hlm. || %1$d trang
book_reading_label || Reading || 읽는 중 || 読書中 || 閱讀中 || Leyendo || Lendo || Am Lesen || En cours || Sedang Dibaca || Đang đọc
book_wish_label || Want to read || 읽고 싶은 책 || 読みたい本 || 想讀的書 || Por leer || Quero ler || Leseliste || À lire || Ingin dibaca || Muốn đọc
btn_mark_done || Mark finished || 완독 기록 || 読了にする || 標記完讀 || Marcar terminado || Marcar concluído || Als gelesen markieren || Marquer terminé || Tandai selesai || Đánh dấu xong
toast_book_done || Finished! Moved to Finished || 완독으로 기록했어요! || 読了に記録しました || 已標記為完讀 || ¡Terminado! Movido a Terminados || Concluído! Movido para Concluídos || Fertig! Unter Gelesen abgelegt || Terminé ! Déplacé dans Terminés || Selesai! Dipindahkan ke Selesai || Đã xong! Chuyển sang Đã đọc xong
toast_book_added || Book added || 책을 추가했어요 || 本を追加しました || 已新增書籍 || Libro añadido || Livro adicionado || Buch hinzugefügt || Livre ajouté || Buku ditambahkan || Đã thêm sách
toast_book_updated || Saved || 저장했어요 || 保存しました || 已儲存 || Guardado || Salvo || Gespeichert || Enregistré || Tersimpan || Đã lưu
toast_book_deleted || Deleted || 삭제했어요 || 削除しました || 已刪除 || Eliminado || Excluído || Gelöscht || Supprimé || Dihapus || Đã xóa
toast_title_required || Please enter a title || 제목을 입력해 주세요 || タイトルを入力してください || 請輸入書名 || Introduce un título || Informe um título || Bitte einen Titel eingeben || Veuillez saisir un titre || Masukkan judul || Vui lòng nhập tên sách
dialog_add_title || Add book || 책 추가 || 書籍を追加 || 新增書籍 || Añadir libro || Adicionar livro || Buch hinzufügen || Ajouter un livre || Tambah buku || Thêm sách
field_title || Title || 제목 || タイトル || 書名 || Título || Título || Titel || Titre || Judul || Tên sách
field_title_hint || Book title || 책 제목 || 本のタイトル || 書名 || Título del libro || Título do livro || Buchtitel || Titre du livre || Judul buku || Tên sách
field_author || Author || 저자 || 著者 || 作者 || Autor || Autor || Autor || Auteur || Penulis || Tác giả
field_author_hint || Author (optional) || 저자 (선택) || 著者（任意） || 作者（選填） || Autor (opcional) || Autor (opcional) || Autor (optional) || Auteur (facultatif) || Penulis (opsional) || Tác giả (không bắt buộc)
field_total_pages || Total pages || 총 페이지 || 総ページ数 || 總頁數 || Páginas totales || Total de páginas || Seiten gesamt || Pages totales || Total halaman || Tổng số trang
field_total_pages_hint || e.g. 320 || 예: 320 || 例: 320 || 例：320 || ej. 320 || ex.: 320 || z. B. 320 || ex. 320 || mis. 320 || VD: 320
field_current_page || Current page || 현재 페이지 || 現在のページ || 目前頁數 || Página actual || Página atual || Aktuelle Seite || Page actuelle || Halaman saat ini || Trang hiện tại
field_current_page_hint || e.g. 120 || 예: 120 || 例: 120 || 例：120 || ej. 120 || ex.: 120 || z. B. 120 || ex. 120 || mis. 120 || VD: 120
field_status || Status || 상태 || 状態 || 狀態 || Estado || Status || Status || Statut || Status || Trạng thái
field_rating || Rating || 별점 || 評価 || 評分 || Valoración || Avaliação || Bewertung || Note || Penilaian || Đánh giá
field_rating_none || No rating || 별점 없음 || 評価なし || 未評分 || Sin valoración || Sem avaliação || Keine Bewertung || Sans note || Tanpa penilaian || Chưa đánh giá
field_cover_color || Cover color || 표지 색상 || 表紙カラー || 封面顏色 || Color de portada || Cor da capa || Coverfarbe || Couleur de couverture || Warna sampul || Màu bìa
field_memo || Short review || 한줄평·메모 || ひとことメモ || 短評・備註 || Reseña corta || Resenha curta || Kurznotiz || Avis court || Ulasan singkat || Nhận xét ngắn
field_memo_hint || A short thought about this book || 이 책에 대한 짧은 생각 || この本のひとこと感想 || 對這本書的簡短想法 || Una breve opinión sobre este libro || Um pensamento curto sobre este livro || Ein kurzer Gedanke zum Buch || Une courte pensée sur ce livre || Pikiran singkat tentang buku ini || Vài dòng cảm nghĩ về cuốn sách
field_notes || Notes & quotes || 메모·인용구 || メモ・引用 || 備註・金句 || Notas y citas || Notas e citações || Notizen & Zitate || Notes et citations || Catatan & kutipan || Ghi chú & trích dẫn
field_note_hint || Quote or memo || 인용구나 메모 || 引用やメモ || 金句或備註 || Cita o nota || Citação ou nota || Zitat oder Notiz || Citation ou note || Kutipan atau catatan || Trích dẫn hoặc ghi chú
p_field_hint || p. || 쪽 || 頁 || 頁 || pág. || pág. || S. || p. || hlm. || tr.
btn_add_note || Add || 추가 || 追加 || 新增 || Añadir || Adicionar || Hinzufügen || Ajouter || Tambah || Thêm
notes_empty || No notes yet || 아직 메모가 없어요 || まだメモがありません || 還沒有備註 || Aún no hay notas || Ainda não há notas || Noch keine Notizen || Aucune note pour l’instant || Belum ada catatan || Chưa có ghi chú
toast_note_added || Note added || 메모를 추가했어요 || メモを追加しました || 已新增備註 || Nota añadida || Nota adicionada || Notiz hinzugefügt || Note ajoutée || Catatan ditambahkan || Đã thêm ghi chú
toast_note_empty || Please enter a note || 메모를 입력해 주세요 || メモを入力してください || 請輸入備註 || Escribe una nota || Digite uma nota || Bitte eine Notiz eingeben || Veuillez saisir une note || Masukkan catatan || Vui lòng nhập ghi chú
btn_save || Save || 저장 || 保存 || 儲存 || Guardar || Salvar || Speichern || Enregistrer || Simpan || Lưu
btn_delete || Delete || 삭제 || 削除 || 刪除 || Eliminar || Excluir || Löschen || Supprimer || Hapus || Xóa
btn_cancel || Cancel || 취소 || キャンセル || 取消 || Cancelar || Cancelar || Abbrechen || Annuler || Batal || Hủy
btn_close || Close || 닫기 || 閉じる || 關閉 || Cerrar || Fechar || Schließen || Fermer || Tutup || Đóng
dialog_delete_book_title || Delete book || 책 삭제 || 書籍を削除 || 刪除書籍 || Eliminar libro || Excluir livro || Buch löschen || Supprimer le livre || Hapus buku || Xóa sách
dialog_delete_book_msg || Delete this book and its notes? || 이 책과 메모를 모두 삭제할까요? || この本とメモをすべて削除しますか？ || 要刪除這本書和所有備註嗎？ || ¿Eliminar este libro y sus notas? || Excluir este livro e suas notas? || Dieses Buch und seine Notizen löschen? || Supprimer ce livre et ses notes ? || Hapus buku ini dan catatannya? || Xóa cuốn sách và ghi chú của nó?
toast_note_deleted || Note deleted || 메모를 삭제했어요 || メモを削除しました || 已刪除備註 || Nota eliminada || Nota excluída || Notiz gelöscht || Note supprimée || Catatan dihapus || Đã xóa ghi chú
timer_today || Today’s reading || 오늘 읽은 시간 || 今日の読書時間 || 今日閱讀時間 || Lectura de hoy || Leitura de hoje || Heutige Lesezeit || Lecture du jour || Baca hari ini || Thời gian đọc hôm nay
timer_select_book || Book to read || 읽을 책 || 読む本 || 要讀的書 || Libro a leer || Livro para ler || Buch zum Lesen || Livre à lire || Buku yang dibaca || Sách đang đọc
timer_no_book || No book selected || 선택한 책 없음 || 本が未選択 || 未選擇書籍 || Ningún libro seleccionado || Nenhum livro selecionado || Kein Buch gewählt || Aucun livre sélectionné || Tidak ada buku dipilih || Chưa chọn sách
timer_start || Start || 시작 || 開始 || 開始 || Iniciar || Iniciar || Start || Démarrer || Mulai || Bắt đầu
timer_pause || Pause || 일시정지 || 一時停止 || 暫停 || Pausar || Pausar || Pause || Pause || Jeda || Tạm dừng
timer_stop || Stop & save || 정지·저장 || 停止して保存 || 停止並儲存 || Detener y guardar || Parar e salvar || Stoppen & speichern || Arrêter et enregistrer || Berhenti & simpan || Dừng & lưu
timer_idle_hint || Tap Start and reading time is saved automatically || 시작을 누르면 읽은 시간이 자동으로 쌓여요 || 開始を押すと読書時間が自動で記録されます || 按下開始後自動累積閱讀時間 || Pulsa Iniciar y el tiempo de lectura se guarda solo || Toque Iniciar e o tempo de leitura é salvo automaticamente || Auf Start tippen – die Lesezeit wird automatisch gespeichert || Appuyez sur Démarrer, le temps de lecture est enregistré automatiquement || Tekan Mulai dan waktu baca tercatat otomatis || Nhấn Bắt đầu để tự động ghi thời gian đọc
timer_running_hint || Recording your reading time || 읽은 시간을 기록하고 있어요 || 読書時間を記録中です || 正在記錄閱讀時間 || Registrando tu tiempo de lectura || Registrando seu tempo de leitura || Lesezeit wird erfasst || Temps de lecture en cours d’enregistrement || Mencatat waktu baca Anda || Đang ghi thời gian đọc
timer_paused_hint || Paused — resume or stop & save || 일시정지됨 — 이어 읽거나 저장하세요 || 一時停止中 — 再開するか保存してください || 已暫停 — 可繼續或停止並儲存 || En pausa: reanuda o detén y guarda || Pausado — retome ou pare e salve || Pausiert – fortsetzen oder speichern || En pause — reprenez ou enregistrez || Dijeda — lanjutkan atau simpan || Đã tạm dừng — tiếp tục hoặc dừng & lưu
timer_saved_toast || Saved %1$s of reading time || %1$s 독서 시간을 저장했어요 || 読書時間 %1$s を保存しました || 已儲存 %1$s 閱讀時間 || Guardado %1$s de lectura || Salvo %1$s de leitura || %1$s Lesezeit gespeichert || %1$s de lecture enregistré || Menyimpan %1$s waktu baca || Đã lưu %1$s thời gian đọc
timer_today_short || Today %1$s || 오늘 %1$s || 今日 %1$s || 今日 %1$s || Hoy %1$s || Hoje %1$s || Heute %1$s || Aujourd’hui %1$s || Hari ini %1$s || Hôm nay %1$s
timer_recent || Recent sessions || 최근 독서 기록 || 最近の記録 || 最近閱讀紀錄 || Sesiones recientes || Sessões recentes || Letzte Sitzungen || Séances récentes || Sesi terbaru || Phiên gần đây
timer_no_sessions || No reading sessions yet || 아직 독서 기록이 없어요 || まだ読書記録がありません || 還沒有閱讀紀錄 || Aún no hay sesiones || Ainda não há sessões || Noch keine Sitzungen || Aucune séance pour l’instant || Belum ada sesi baca || Chưa có phiên đọc nào
timer_session_unknown_book || No book || 선택 없음 || 選択なし || 未選擇 || Sin libro || Sem livro || Kein Buch || Aucun livre || Tanpa buku || Không chọn sách
stats_period_month || Monthly || 월별 || 月別 || 按月 || Mensual || Mensal || Monatlich || Mensuel || Bulanan || Theo tháng
stats_period_year || Yearly || 연별 || 年別 || 按年 || Anual || Anual || Jährlich || Annuel || Tahunan || Theo năm
stats_metric_books || Books finished || 완독 권수 || 読了冊数 || 完讀本數 || Libros terminados || Livros concluídos || Gelesene Bücher || Livres terminés || Buku selesai || Sách đã xong
stats_metric_pages || Pages || 총 페이지 || ページ数 || 頁數 || Páginas || Páginas || Seiten || Pages || Halaman || Số trang
stats_metric_time || Reading time || 독서 시간 || 読書時間 || 閱讀時間 || Tiempo de lectura || Tempo de leitura || Lesezeit || Temps de lecture || Waktu baca || Thời gian đọc
stats_books_unit || %1$d books || %1$d권 || %1$d冊 || %1$d 本 || %1$d libros || %1$d livros || %1$d Bücher || %1$d livres || %1$d buku || %1$d cuốn
stats_pages_unit || %1$d pages || %1$d페이지 || %1$dページ || %1$d 頁 || %1$d páginas || %1$d páginas || %1$d Seiten || %1$d pages || %1$d halaman || %1$d trang
stats_summary_month || This month || 이번 달 || 今月 || 本月 || Este mes || Este mês || Dieser Monat || Ce mois-ci || Bulan ini || Tháng này
stats_summary_year || This year || 올해 || 今年 || 今年 || Este año || Este ano || Dieses Jahr || Cette année || Tahun ini || Năm nay
stats_chart_month || Last 6 months || 최근 6개월 || 直近6か月 || 最近 6 個月 || Últimos 6 meses || Últimos 6 meses || Letzte 6 Monate || 6 derniers mois || 6 bulan terakhir || 6 tháng gần đây
stats_chart_year || Last 5 years || 최근 5년 || 直近5年 || 最近 5 年 || Últimos 5 años || Últimos 5 anos || Letzte 5 Jahre || 5 dernières années || 5 tahun terakhir || 5 năm gần đây
stats_empty_hint || Finish a book or run the reading timer to see stats here. || 책을 완독하거나 타이머를 사용하면 통계가 쌓여요. || 本を読了にしたりタイマーを使うと統計が表示されます。 || 將書籍標記完讀或使用計時器後，這裡就會出現統計。 || Termina un libro o usa el temporizador para ver estadísticas. || Conclua um livro ou use o cronômetro para ver as estatísticas. || Markieren Sie ein Buch als gelesen oder nutzen Sie den Timer für Statistiken. || Terminez un livre ou utilisez le minuteur pour voir des statistiques. || Selesaikan buku atau gunakan pengatur waktu untuk melihat statistik. || Đánh dấu xong sách hoặc dùng đồng hồ đọc để xem thống kê.
stats_hours_minutes || %1$d h %2$d min || %1$d시간 %2$d분 || %1$d時間%2$d分 || %1$d 小時 %2$d 分 || %1$d h %2$d min || %1$d h %2$d min || %1$d Std. %2$d Min. || %1$d h %2$d min || %1$d jam %2$d mnt || %1$d giờ %2$d phút
stats_minutes || %1$d min || %1$d분 || %1$d分 || %1$d 分鐘 || %1$d min || %1$d min || %1$d Min. || %1$d min || %1$d mnt || %1$d phút
remove_ads_title || Remove ads || 광고 제거 || 広告を削除 || 移除廣告 || Eliminar anuncios || Remover anúncios || Werbung entfernen || Supprimer les pubs || Hapus iklan || Xóa quảng cáo
remove_ads_sub || Remove the bottom banner permanently with a one-time purchase. All reading records stay free and stored only on this device. || 1회성 결제로 하단 배너를 영구히 없애요. 모든 독서 기록은 계속 무료이며 이 기기에만 저장돼요. || 買い切りの1回払いで下部バナーを永久に非表示にします。読書記録はすべて無料でこの端末にのみ保存されます。 || 一次購買即可永久移除底部橫幅。所有閱讀紀錄維持免費並只儲存在本裝置。 || Elimina el banner inferior para siempre con una compra única. Todos los registros de lectura siguen siendo gratis y solo se guardan en este dispositivo. || Remova o banner inferior permanentemente com uma compra única. Todos os registros de leitura continuam grátis e ficam apenas neste aparelho. || Entfernen Sie das untere Banner dauerhaft mit einem Einmalkauf. Alle Leseeinträge bleiben kostenlos und nur auf diesem Gerät. || Supprimez définitivement la bannière du bas avec un achat unique. Tous les registres de lecture restent gratuits et stockés sur cet appareil. || Hapus banner bawah secara permanen dengan sekali pembelian. Semua catatan baca tetap gratis dan hanya tersimpan di perangkat ini. || Xóa vĩnh viễn biểu ngữ dưới cùng với một lần mua. Mọi ghi chép đọc vẫn miễn phí và chỉ lưu trên thiết bị này.
remove_ads_button || Remove ads · %1$s || 광고 제거 · %1$s || 広告を削除 · %1$s || 移除廣告 · %1$s || Eliminar anuncios · %1$s || Remover anúncios · %1$s || Werbung entfernen · %1$s || Supprimer les pubs · %1$s || Hapus iklan · %1$s || Xóa quảng cáo · %1$s
remove_ads_done_badge || Ads removed ✓ || 광고 제거 완료 ✓ || 広告削除済み ✓ || 已移除廣告 ✓ || Anuncios eliminados ✓ || Anúncios removidos ✓ || Werbung entfernt ✓ || Pubs supprimées ✓ || Iklan dihapus ✓ || Đã xóa quảng cáo ✓
remove_ads_done_sub || Thanks! The bottom banner is hidden. || 감사합니다! 하단 배너가 숨겨졌어요. || ありがとうございます！下部バナーは非表示になりました。 || 謝謝！底部橫幅已隱藏。 || ¡Gracias! El banner inferior está oculto. || Obrigado! O banner inferior está oculto. || Danke! Das untere Banner ist ausgeblendet. || Merci ! La bannière du bas est masquée. || Terima kasih! Banner bawah disembunyikan. || Cảm ơn! Biểu ngữ dưới cùng đã được ẩn.
remove_ads_restore || Restore purchase || 구매 복원 || 購入を復元 || 恢復購買 || Restaurar compra || Restaurar compra || Kauf wiederherstellen || Restaurer l’achat || Pulihkan pembelian || Khôi phục giao dịch
remove_ads_play_note || One-time purchase via Google Play · non-recurring || Google Play 1회성 결제 · 자동 갱신 없음 || Google Play の買い切り · 自動更新なし || Google Play 一次購買 · 不會自動續訂 || Compra única en Google Play · sin renovación || Compra única via Google Play · não recorrente || Einmalkauf über Google Play · keine Verlängerung || Achat unique via Google Play · sans renouvellement || Sekali beli lewat Google Play · tanpa perpanjangan || Mua một lần qua Google Play · không tự động gia hạn
remove_ads_status_connecting || Connecting to Google Play… || Google Play 에 연결하는 중… || Google Play に接続中… || 正在連線 Google Play… || Conectando con Google Play… || Conectando ao Google Play… || Verbinde mit Google Play… || Connexion à Google Play… || Menghubungkan ke Google Play… || Đang kết nối Google Play…
remove_ads_status_connected || Connected to Google Play. || Google Play 에 연결됐어요. || Google Play に接続しました。 || 已連線 Google Play。 || Conectado a Google Play. || Conectado ao Google Play. || Mit Google Play verbunden. || Connecté à Google Play. || Terhubung ke Google Play. || Đã kết nối Google Play.
remove_ads_status_unavailable || Google Play is not available. Please try again later. || Google Play 를 사용할 수 없어요. 잠시 후 다시 시도해 주세요. || Google Play を利用できません。しばらくしてからお試しください。 || 無法使用 Google Play，請稍後再試。 || Google Play no está disponible. Inténtalo más tarde. || O Google Play não está disponível. Tente novamente mais tarde. || Google Play ist nicht verfügbar. Bitte später erneut versuchen. || Google Play indisponible. Réessayez plus tard. || Google Play tidak tersedia. Coba lagi nanti. || Không thể dùng Google Play. Vui lòng thử lại sau.
remove_ads_status_product_unavailable || Could not find the Remove ads item. Please try again later. || 광고 제거 상품을 찾을 수 없어요. 잠시 후 다시 시도해 주세요. || 広告削除の商品が見つかりません。しばらくしてからお試しください。 || 找不到「移除廣告」商品，請稍後再試。 || No se encontró el producto Eliminar anuncios. Inténtalo más tarde. || Não foi possível encontrar o item Remover anúncios. Tente mais tarde. || Der Artikel Werbung entfernen wurde nicht gefunden. Bitte später erneut versuchen. || Article Supprimer les pubs introuvable. Réessayez plus tard. || Produk Hapus iklan tidak ditemukan. Coba lagi nanti. || Không tìm thấy mục Xóa quảng cáo. Vui lòng thử lại sau.
remove_ads_status_purchasing || Opening Google Play payment… || Google Play 결제 화면을 여는 중… || Google Play の決済画面を開いています… || 正在開啟 Google Play 付款畫面… || Abriendo el pago de Google Play… || Abrindo o pagamento do Google Play… || Google-Play-Zahlung wird geöffnet… || Ouverture du paiement Google Play… || Membuka pembayaran Google Play… || Đang mở thanh toán Google Play…
remove_ads_status_pending || Payment is pending. Ads will disappear once approved. || 결제를 승인하고 있어요. 승인되면 광고가 자동으로 사라져요. || 決済の承認待ちです。承認されると広告が自動で消えます。 || 正在等待付款核准，核准後廣告會自動消失。 || El pago está pendiente. Los anuncios desaparecerán cuando se apruebe. || O pagamento está pendente. Os anúncios somem quando for aprovado. || Zahlung ausstehend. Nach Bestätigung verschwindet die Werbung automatisch. || Paiement en attente. Les pubs disparaissent dès validation. || Pembayaran tertunda. Iklan hilang setelah disetujui. || Thanh toán đang chờ duyệt. Quảng cáo sẽ tự biến mất khi được duyệt.
remove_ads_status_purchased || Ads removed! || 광고를 제거했어요! || 広告を削除しました！ || 已移除廣告！ || ¡Anuncios eliminados! || Anúncios removidos! || Werbung entfernt! || Pubs supprimées ! || Iklan dihapus! || Đã xóa quảng cáo!
remove_ads_status_restored || Restored your purchase. || 기존 구매를 복원했어요. || 購入を復元しました。 || 已恢復購買。 || Compra restaurada. || Compra restaurada. || Kauf wiederhergestellt. || Achat restauré. || Pembelian dipulihkan. || Đã khôi phục giao dịch.
remove_ads_status_restore_empty || No purchase found to restore. || 복원할 구매 내역이 없어요. || 復元できる購入が見つかりません。 || 沒有可恢復的購買紀錄。 || No se encontró ninguna compra para restaurar. || Nenhuma compra encontrada para restaurar. || Kein Kauf zum Wiederherstellen gefunden. || Aucun achat à restaurer. || Tidak ada pembelian untuk dipulihkan. || Không tìm thấy giao dịch để khôi phục.
remove_ads_status_canceled || Purchase canceled. || 구매를 취소했어요. || 購入をキャンセルしました。 || 已取消購買。 || Compra cancelada. || Compra cancelada. || Kauf abgebrochen. || Achat annulé. || Pembelian dibatalkan. || Đã hủy giao dịch.
remove_ads_status_failed || Could not complete the purchase. Please try again. || 결제를 완료하지 못했어요. 다시 시도해 주세요. || 購入を完了できませんでした。もう一度お試しください。 || 無法完成購買，請再試一次。 || No se pudo completar la compra. Inténtalo de nuevo. || Não foi possível concluir a compra. Tente novamente. || Kauf konnte nicht abgeschlossen werden. Bitte erneut versuchen. || L’achat n’a pas abouti. Réessayez. || Pembelian tidak selesai. Coba lagi. || Không thể hoàn tất giao dịch. Vui lòng thử lại.
remove_ads_status_already_owned || This account already owns Remove ads. Restoring… || 이 계정은 이미 광고 제거를 구매했어요. 복원하는 중… || このアカウントはすでに広告削除を購入済みです。復元中… || 此帳號已購買「移除廣告」，正在恢復… || Esta cuenta ya tiene Eliminar anuncios. Restaurando… || Esta conta já possui Remover anúncios. Restaurando… || Dieses Konto besitzt Werbung entfernen bereits. Wiederherstellung… || Ce compte possède déjà Supprimer les pubs. Restauration… || Akun ini sudah memiliki Hapus iklan. Memulihkan… || Tài khoản này đã mua Xóa quảng cáo. Đang khôi phục…
settings_section_backup || Backup & restore || 백업·복원 || バックアップ・復元 || 備份與還原 || Copia y restauración || Backup e restauração || Sichern & wiederherstellen || Sauvegarde et restauration || Cadangan & pemulihan || Sao lưu & khôi phục
backup_csv_export || Export CSV || CSV 내보내기 || CSV 書き出し || 匯出 CSV || Exportar CSV || Exportar CSV || CSV exportieren || Exporter en CSV || Ekspor CSV || Xuất CSV
backup_csv_export_desc || Save your books as a spreadsheet-ready CSV file || 책 목록을 스프레드시트에서 열 수 있는 CSV 파일로 저장 || 本の一覧を表計算ソフトで開けるCSVファイルに保存 || 將書單存成可用試算表開啟的 CSV 檔 || Guarda tus libros en un archivo CSV para hojas de cálculo || Salve seus livros em um arquivo CSV para planilhas || Speichern Sie Ihre Bücher als CSV-Datei für Tabellenprogramme || Enregistrez vos livres dans un fichier CSV pour tableur || Simpan daftar buku sebagai file CSV untuk spreadsheet || Lưu danh sách sách thành tệp CSV mở được bằng bảng tính
backup_json_export || Export JSON backup || JSON 백업 || JSON バックアップ || 匯出 JSON 備份 || Exportar copia JSON || Exportar backup JSON || JSON-Backup exportieren || Exporter une sauvegarde JSON || Ekspor cadangan JSON || Xuất bản sao lưu JSON
backup_json_export_desc || Save all books, notes and reading time in one file || 책·메모·독서 시간을 한 파일에 통째로 저장 || 本・メモ・読書時間を1つのファイルにまとめて保存 || 將書籍、備註與閱讀時間全部存成一個檔案 || Guarda libros, notas y tiempo de lectura en un solo archivo || Salve livros, notas e tempo de leitura em um único arquivo || Alle Bücher, Notizen und Lesezeiten in einer Datei speichern || Enregistrez livres, notes et temps de lecture dans un seul fichier || Simpan semua buku, catatan, dan waktu baca dalam satu file || Lưu toàn bộ sách, ghi chú và thời gian đọc vào một tệp
backup_csv_import || Import CSV || CSV 가져오기 || CSV 読み込み || 匯入 CSV || Importar CSV || Importar CSV || CSV importieren || Importer un CSV || Impor CSV || Nhập CSV
backup_csv_import_desc || Add books from a CSV exported here || 여기서 내보낸 CSV의 책을 책장에 추가 || 書き出したCSVの本を本棚に追加 || 把從這裡匯出的 CSV 書籍加入書櫃 || Añade libros desde un CSV exportado aquí || Adicione livros de um CSV exportado aqui || Fügen Sie Bücher aus einer exportierten CSV hinzu || Ajoutez des livres depuis un CSV exporté ici || Tambahkan buku dari CSV yang diekspor di sini || Thêm sách từ tệp CSV đã xuất ở đây
backup_json_import || Restore JSON backup || JSON 복원 || JSON 復元 || 還原 JSON 備份 || Restaurar copia JSON || Restaurar backup JSON || JSON-Backup wiederherstellen || Restaurer une sauvegarde JSON || Pulihkan cadangan JSON || Khôi phục bản sao lưu JSON
backup_json_import_desc || Replace current records with a backup file || 백업 파일로 현재 기록을 통째로 되돌리기 || バックアップファイルで現在の記録を丸ごと戻す || 用備份檔還原目前的全部紀錄 || Reemplaza los registros actuales con un archivo de copia || Substitui os registros atuais por um arquivo de backup || Ersetzt die aktuellen Einträge durch eine Sicherungsdatei || Remplace les enregistrements par un fichier de sauvegarde || Ganti catatan saat ini dengan file cadangan || Thay thế dữ liệu hiện tại bằng tệp sao lưu
backup_done_csv || Exported %1$d books to CSV || %1$d권을 CSV로 내보냈어요 || %1$d冊をCSVに書き出しました || 已將 %1$d 本書匯出為 CSV || Exportados %1$d libros a CSV || Exportados %1$d livros para CSV || %1$d Bücher als CSV exportiert || %1$d livres exportés en CSV || %1$d buku diekspor ke CSV || Đã xuất %1$d cuốn ra CSV
backup_done_json || Backup saved (%1$d books) || 백업했어요 (%1$d권) || バックアップしました（%1$d冊） || 已備份（%1$d 本） || Copia guardada (%1$d libros) || Backup salvo (%1$d livros) || Backup gespeichert (%1$d Bücher) || Sauvegarde enregistrée (%1$d livres) || Cadangan disimpan (%1$d buku) || Đã lưu bản sao lưu (%1$d cuốn)
backup_imported_csv || Imported %1$d books || %1$d권을 가져왔어요 || %1$d冊を読み込みました || 已匯入 %1$d 本書 || Importados %1$d libros || Importados %1$d livros || %1$d Bücher importiert || %1$d livres importés || %1$d buku diimpor || Đã nhập %1$d cuốn
backup_empty_csv || No books to import || 가져올 책이 없어요 || 読み込める本がありません || 沒有可匯入的書籍 || No hay libros para importar || Nenhum livro para importar || Keine Bücher zum Importieren || Aucun livre à importer || Tidak ada buku untuk diimpor || Không có sách để nhập
backup_invalid || This file can’t be read || 파일을 읽을 수 없어요 || ファイルを読み込めません || 無法讀取這個檔案 || No se puede leer este archivo || Não foi possível ler este arquivo || Diese Datei kann nicht gelesen werden || Impossible de lire ce fichier || File ini tidak dapat dibaca || Không đọc được tệp này
backup_failed || Could not complete || 완료하지 못했어요 || 完了できませんでした || 無法完成 || No se pudo completar || Não foi possível concluir || Konnte nicht abgeschlossen werden || Impossible de terminer || Tidak dapat diselesaikan || Không thể hoàn tất
dialog_restore_title || Restore backup || 백업 복원 || バックアップを復元 || 還原備份 || Restaurar copia || Restaurar backup || Backup wiederherstellen || Restaurer la sauvegarde || Pulihkan cadangan || Khôi phục bản sao lưu
dialog_restore_msg || This replaces all current books, notes and reading time with the backup. Continue? || 지금 있는 책·메모·독서 시간이 모두 백업 내용으로 바뀌어요. 계속할까요? || 現在の本・メモ・読書時間がすべてバックアップの内容に置き換わります。続けますか？ || 目前的書籍、備註與閱讀時間將全部被備份內容取代，要繼續嗎？ || Esto reemplaza todos los libros, notas y tiempo de lectura actuales por la copia. ¿Continuar? || Isso substitui todos os livros, notas e tempo de leitura atuais pelo backup. Continuar? || Dadurch werden alle aktuellen Bücher, Notizen und Lesezeiten durch das Backup ersetzt. Fortfahren? || Cela remplace tous les livres, notes et temps de lecture par la sauvegarde. Continuer ? || Ini mengganti semua buku, catatan, dan waktu baca saat ini dengan cadangan. Lanjutkan? || Thao tác này thay toàn bộ sách, ghi chú và thời gian đọc hiện tại bằng bản sao lưu. Tiếp tục?
btn_restore || Restore || 복원 || 復元 || 還原 || Restaurar || Restaurar || Wiederherstellen || Restaurer || Pulihkan || Khôi phục
backup_done_restore || Restored %1$d books || %1$d권을 복원했어요 || %1$d冊を復元しました || 已還原 %1$d 本書 || Restaurados %1$d libros || Restaurados %1$d livros || %1$d Bücher wiederhergestellt || %1$d livres restaurés || %1$d buku dipulihkan || Đã khôi phục %1$d cuốn
settings_section_display || Display || 화면 || 表示 || 顯示 || Pantalla || Tela || Anzeige || Affichage || Tampilan || Hiển thị
settings_language || Language || 언어 || 言語 || 語言 || Idioma || Idioma || Sprache || Langue || Bahasa || Ngôn ngữ
settings_language_system || System language || 시스템 언어 || システム言語 || 系統語言 || Idioma del sistema || Idioma do sistema || Systemsprache || Langue du système || Bahasa sistem || Ngôn ngữ hệ thống
settings_theme || Theme || 테마 || テーマ || 主題 || Tema || Tema || Design || Thème || Tema || Giao diện
theme_system || System || 시스템 || システム || 系統 || Sistema || Sistema || System || Système || Sistem || Hệ thống
theme_light || Light || 라이트 || ライト || 淺色 || Claro || Claro || Hell || Clair || Terang || Sáng
theme_dark || Dark || 다크 || ダーク || 深色 || Oscuro || Escuro || Dunkel || Sombre || Gelap || Tối
dialog_language_title || Language || 언어 || 言語 || 語言 || Idioma || Idioma || Sprache || Langue || Bahasa || Ngôn ngữ
dialog_theme_title || Theme || 테마 || テーマ || 主題 || Tema || Tema || Design || Thème || Tema || Giao diện
settings_section_about || About || 안내 || 情報 || 關於 || Información || Informações || Info || À propos || Tentang || Giới thiệu
settings_contact || Contact · App info || 문의하기 · 앱 정보 || お問い合わせ・アプリ情報 || 聯絡我們・應用資訊 || Contacto · Info de la app || Contato · Sobre o app || Kontakt · App-Info || Contact · Infos app || Kontak · Info aplikasi || Liên hệ · Thông tin ứng dụng
settings_privacy || Privacy Policy || 개인정보처리방침 || プライバシーポリシー || 隱私權政策 || Política de privacidad || Política de privacidade || Datenschutzerklärung || Politique de confidentialité || Kebijakan Privasi || Chính sách quyền riêng tư
privacy_policy || Privacy Policy || 개인정보처리방침 || プライバシーポリシー || 隱私權政策 || Política de privacidad || Política de privacidade || Datenschutzerklärung || Politique de confidentialité || Kebijakan Privasi || Chính sách quyền riêng tư
settings_version || Version || 버전 || バージョン || 版本 || Versión || Versão || Version || Version || Versi || Phiên bản
app_version_label || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0 || v1.0.0
settings_local_only || All books, notes and reading time are stored only on this device. No login, no subscription, and nothing is sent to a server. || 모든 책·메모·독서 시간은 이 기기에만 저장돼요. 로그인이나 구독이 없고 서버로 보내는 정보도 없어요. || 本・メモ・読書時間はすべてこの端末にのみ保存されます。ログインもサブスクもなく、サーバーに送る情報はありません。 || 所有書籍、備註與閱讀時間只儲存在本裝置。不需登入、沒有訂閱，也不會傳送任何資料到伺服器。 || Todos los libros, notas y tiempo de lectura se guardan solo en este dispositivo. Sin inicio de sesión, sin suscripción y nada se envía a un servidor. || Todos os livros, notas e tempo de leitura ficam apenas neste aparelho. Sem login, sem assinatura e nada é enviado a servidores. || Alle Bücher, Notizen und Lesezeiten werden nur auf diesem Gerät gespeichert. Kein Login, kein Abo und nichts wird an einen Server gesendet. || Tous les livres, notes et temps de lecture sont stockés uniquement sur cet appareil. Sans compte, sans abonnement, rien n’est envoyé à un serveur. || Semua buku, catatan, dan waktu baca hanya tersimpan di perangkat ini. Tanpa login, tanpa langganan, dan tidak ada yang dikirim ke server. || Toàn bộ sách, ghi chú và thời gian đọc chỉ lưu trên thiết bị này. Không cần đăng nhập, không đăng ký và không gửi gì lên máy chủ.
settings_admob_notice || This app shows a bottom banner ad via Google AdMob. You can remove ads with a one-time purchase in-app. || 이 앱은 Google AdMob 하단 배너 광고를 표시해요. 인앱 결제로 광고를 한 번에 영구히 제거할 수 있어요. || このアプリは Google AdMob の下部バナー広告を表示します。アプリ内の買い切り購入で広告を永久に削除できます。 || 本應用程式透過 Google AdMob 顯示底部橫幅廣告，可在應用程式內一次購買永久移除廣告。 || Esta app muestra un banner inferior mediante Google AdMob. Puedes eliminar los anuncios con una compra única dentro de la app. || Este app mostra um banner inferior via Google AdMob. Você pode remover os anúncios com uma compra única no app. || Diese App zeigt ein unteres Banner über Google AdMob. Sie können die Werbung mit einem Einmalkauf in der App entfernen. || Cette app affiche une bannière en bas via Google AdMob. Vous pouvez supprimer les pubs avec un achat unique dans l’app. || Aplikasi ini menampilkan banner bawah melalui Google AdMob. Anda dapat menghapus iklan dengan sekali pembelian di aplikasi. || Ứng dụng hiển thị biểu ngữ dưới cùng qua Google AdMob. Bạn có thể xóa quảng cáo bằng một lần mua trong ứng dụng.
contact_title || Contact · App info || 문의하기 · 앱 정보 || お問い合わせ・アプリ情報 || 聯絡我們・應用資訊 || Contacto · Info de la app || Contato · Sobre o app || Kontakt · App-Info || Contact · Infos app || Kontak · Info aplikasi || Liên hệ · Thông tin ứng dụng
contact_operator || Operator || 운영자 || 運営者 || 營運者 || Operador || Operador || Betreiber || Exploitant || Operator || Người vận hành
contact_email || Email || 이메일 || メール || 電子郵件 || Correo || E-mail || E-Mail || E-mail || Email || Email
contact_mail || Send email || 메일 보내기 || メールを送る || 寄送郵件 || Enviar correo || Enviar e-mail || E-Mail senden || Envoyer un e-mail || Kirim email || Gửi email
contact_copy_email || Copy email || 이메일 복사 || メールをコピー || 複製電子郵件 || Copiar correo || Copiar e-mail || E-Mail kopieren || Copier l’e-mail || Salin email || Sao chép email
contact_email_copied || Email copied || 이메일을 복사했어요 || メールをコピーしました || 已複製電子郵件 || Correo copiado || E-mail copiado || E-Mail kopiert || E-mail copié || Email disalin || Đã sao chép email
contact_page || Contact page || 문의 페이지 || お問い合わせページ || 聯絡頁面 || Página de contacto || Página de contato || Kontaktseite || Page de contact || Halaman kontak || Trang liên hệ
toast_open_failed || No app can open this || 열 수 있는 앱이 없어요 || 開けるアプリがありません || 沒有可開啟的應用程式 || Ninguna app puede abrir esto || Nenhum app pode abrir isto || Keine App kann dies öffnen || Aucune app ne peut ouvrir ceci || Tidak ada aplikasi untuk membukanya || Không có ứng dụng nào mở được
toast_cant_open_browser || Could not open the browser || 브라우저를 열 수 없어요 || ブラウザを開けませんでした || 無法開啟瀏覽器 || No se pudo abrir el navegador || Não foi possível abrir o navegador || Browser konnte nicht geöffnet werden || Impossible d’ouvrir le navigateur || Tidak dapat membuka browser || Không thể mở trình duyệt
privacy_policy_url || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html || https://jootaanim.github.io/reading-log/privacy-policy.html
contact_url || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html || https://jootaanim.github.io/reading-log/contact.html
admob_banner_unit_id || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574 || ca-app-pub-4656291081553950/5561194574
"""


def parse():
    rows = []
    for line in RAW.strip().splitlines():
        parts = [p.strip() for p in line.split("||")]
        assert len(parts) == 11, (len(parts), parts[0])
        rows.append(parts)
    return rows


def xml_value(text: str) -> str:
    # Android 리소스에는 % 포맷 인자가 있으므로 % 이스케이프는 하지 않는다.
    return escape(text, {'"': "&quot;"})


def main():
    rows = parse()
    keys = [r[0] for r in rows]
    assert len(keys) == len(set(keys)), "duplicate keys"
    nontranslatable = {"privacy_policy_url", "contact_url", "admob_banner_unit_id"}
    for lang_index, (folder, _) in enumerate(LANGS):
        d = os.path.join(RES, folder)
        os.makedirs(d, exist_ok=True)
        lines = [
            '<?xml version="1.0" encoding="utf-8"?>',
            "<resources>",
        ]
        for row in rows:
            key = row[0]
            value = row[1 + lang_index]
            attrs = f' name="{key}"'
            if key in nontranslatable:
                attrs += ' translatable="false"'
            lines.append(f"    <string{attrs}>{xml_value(value)}</string>")
        lines.append("</resources>")
        with open(os.path.join(d, "strings.xml"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    print(f"wrote {len(LANGS)} locales, {len(rows)} keys each")


if __name__ == "__main__":
    main()
