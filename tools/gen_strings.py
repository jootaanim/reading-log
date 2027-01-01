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
VERSION_LABEL = "v1.0.4"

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
header_tagline || 1-tap finish, reading timer || 1탭 완독 기록과 독서 타이머 || ワンタップ読了記録と読書タイマー || 一鍵完讀紀錄與閱讀計時 || Finaliza con 1 toque y cronómetro de lectura || Conclua com 1 toque e cronômetro de leitura || 1-Tipp-Fertiglesen und Lesetimer || Fin en 1 tap et minuteur de lecture || Selesai 1 ketuk dan pengatur waktu baca || Đánh dấu xong 1 chạm và đồng hồ đọc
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
app_version_label || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4 || v1.0.4
settings_local_only || All books, notes and reading time are stored only on this device. No login or subscription. Only when you run a cover or ISBN search is the search term or ISBN sent to public book services (Google Books, Open Library, Aladin, National Library of Korea). || 모든 책·메모·독서 시간은 이 기기에만 저장돼요. 로그인이나 구독이 없고, 표지·ISBN 검색을 실행할 때만 검색어·ISBN이 공개 도서 정보 서비스(Google Books, Open Library, Aladin, National Library of Korea)로 전송돼요. || 本・メモ・読書時間はすべてこの端末にのみ保存されます。ログインもサブスクもありません。表紙・ISBN検索を実行したときだけ、検索語やISBNが公開書籍サービス（Google Books、Open Library）に送信されます。 || 所有書籍、備註與閱讀時間只儲存在本裝置。不需登入、沒有訂閱。只有執行封面或 ISBN 搜尋時，搜尋字詞或 ISBN 才會傳送到公開書籍服務（Google Books、Open Library）。 || Todos los libros, notas y tiempo de lectura se guardan solo en este dispositivo. Sin inicio de sesión ni suscripción. Solo al buscar por portada o ISBN se envía el término o el ISBN a servicios públicos de libros (Google Books, Open Library, Aladin, National Library of Korea). || Todos os livros, notas e tempo de leitura ficam apenas neste aparelho. Sem login nem assinatura. Só ao buscar por capa ou ISBN o termo ou ISBN é enviado a serviços públicos de livros (Google Books, Open Library, Aladin, National Library of Korea). || Alle Bücher, Notizen und Lesezeiten werden nur auf diesem Gerät gespeichert. Kein Login, kein Abo. Nur bei einer Cover- oder ISBN-Suche werden Suchbegriff oder ISBN an öffentliche Buchdienste (Google Books, Open Library, Aladin, National Library of Korea) gesendet. || Tous les livres, notes et temps de lecture sont stockés uniquement sur cet appareil. Sans compte ni abonnement. Seule une recherche par couverture ou ISBN envoie le terme ou l’ISBN à des services publics de livres (Google Books, Open Library, Aladin, National Library of Korea). || Semua buku, catatan, dan waktu baca hanya tersimpan di perangkat ini. Tanpa login atau langganan. Hanya saat mencari lewat sampul atau ISBN, kata kunci atau ISBN dikirim ke layanan buku publik (Google Books, Open Library, Aladin, National Library of Korea). || Toàn bộ sách, ghi chú và thời gian đọc chỉ lưu trên thiết bị này. Không cần đăng nhập hay đăng ký. Chỉ khi tìm bằng ảnh bìa hoặc ISBN, từ khóa hoặc ISBN mới được gửi đến dịch vụ sách công khai (Google Books, Open Library, Aladin, National Library of Korea).
settings_admob_notice || This app shows a bottom banner ad via Google AdMob. All features are free — no login, no subscription. || 이 앱은 Google AdMob 하단 배너 광고를 표시해요. 모든 기능은 무료이며, 로그인이나 구독이 없어요. || このアプリは Google AdMob の下部バナー広告を表示します。すべての機能は無料で、ログインやサブスクはありません。 || 本應用程式透過 Google AdMob 顯示底部橫幅廣告。所有功能皆免費，無須登入或訂閱。 || Esta app muestra un banner inferior mediante Google AdMob. Todas las funciones son gratis, sin inicio de sesión ni suscripción. || Este app mostra um banner inferior via Google AdMob. Todos os recursos são grátis, sem login nem assinatura. || Diese App zeigt ein unteres Banner über Google AdMob. Alle Funktionen sind kostenlos – kein Login, kein Abo. || Cette app affiche une bannière en bas via Google AdMob. Toutes les fonctionnalités sont gratuites, sans connexion ni abonnement. || Aplikasi ini menampilkan banner bawah melalui Google AdMob. Semua fitur gratis — tanpa login atau langganan. || Ứng dụng hiển thị biểu ngữ dưới cùng qua Google AdMob. Mọi tính năng đều miễn phí — không cần đăng nhập hay đăng ký.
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
field_cover || Cover photo || 표지 사진 || 表紙写真 || 封面照片 || Foto de portada || Foto da capa || Coverfoto || Photo de couverture || Foto sampul || Ảnh bìa
btn_cover_camera || Take cover photo || 표지 사진 찍기 || 表紙を撮影 || 拍攝封面 || Tomar foto de portada || Tirar foto da capa || Cover fotografieren || Prendre une photo || Ambil foto sampul || Chụp ảnh bìa
btn_cover_gallery || Choose from album || 앨범에서 선택 || アルバムから選ぶ || 從相簿選擇 || Elegir del álbum || Escolher do álbum || Aus Album wählen || Choisir dans l’album || Pilih dari album || Chọn từ thư viện
btn_scan_barcode || Scan barcode (ISBN) || 바코드(ISBN) 스캔 || バーコード(ISBN)スキャン || 掃描條碼(ISBN) || Escanear código (ISBN) || Ler código de barras (ISBN) || Barcode (ISBN) scannen || Scanner le code-barres (ISBN) || Pindai barcode (ISBN) || Quét mã vạch (ISBN)
btn_cover_search || Find book info from cover photo || 표지 사진으로 책 정보 찾기 || 表紙写真から書籍情報を検索 || 用封面照片尋找書籍資訊 || Buscar libro con la foto de portada || Buscar livro pela foto da capa || Buchinfos per Coverfoto suchen || Chercher le livre avec la photo || Cari info buku dari foto sampul || Tìm thông tin sách từ ảnh bìa
btn_cover_remove || Remove cover || 표지 지우기 || 表紙を削除 || 移除封面 || Quitar portada || Remover capa || Cover entfernen || Retirer la couverture || Hapus sampul || Xóa ảnh bìa
cover_photo_desc || Book cover photo || 책 표지 사진 || 本の表紙写真 || 書籍封面照片 || Foto de la portada del libro || Foto da capa do livro || Coverfoto des Buches || Photo de la couverture || Foto sampul buku || Ảnh bìa sách
field_publisher || Publisher || 출판사 || 出版社 || 出版社 || Editorial || Editora || Verlag || Éditeur || Penerbit || Nhà xuất bản
field_publisher_hint || Publisher (optional) || 출판사 (선택) || 出版社（任意） || 出版社（選填） || Editorial (opcional) || Editora (opcional) || Verlag (optional) || Éditeur (facultatif) || Penerbit (opsional) || Nhà xuất bản (không bắt buộc)
field_isbn || ISBN || ISBN || ISBN || ISBN || ISBN || ISBN || ISBN || ISBN || ISBN || ISBN
field_isbn_hint || ISBN (optional) || ISBN (선택) || ISBN（任意） || ISBN（選填） || ISBN (opcional) || ISBN (opcional) || ISBN (optional) || ISBN (facultatif) || ISBN (opsional) || ISBN (không bắt buộc)
field_description || About this book || 책 소개 || 書籍の紹介 || 書籍簡介 || Sobre este libro || Sobre este livro || Über dieses Buch || À propos du livre || Tentang buku ini || Giới thiệu sách
cover_searching || Reading the cover and looking up the book… || 표지 사진에서 글자를 읽고 책 정보를 찾는 중… || 表紙の文字を読み取り、書籍情報を検索中… || 正在讀取封面文字並尋找書籍資訊… || Leyendo la portada y buscando el libro… || Lendo a capa e buscando o livro… || Cover wird gelesen, Buch wird gesucht… || Lecture de la couverture et recherche du livre… || Membaca sampul dan mencari buku… || Đang đọc ảnh bìa và tìm thông tin sách…
cover_ocr_empty || No text found on the cover. Type a search term to look it up. || 표지에서 글자를 찾지 못했어요. 검색어를 직접 입력해 찾아보세요. || 表紙から文字を読み取れませんでした。検索語を入力して探してください。 || 無法從封面辨識文字。請輸入關鍵字搜尋。 || No se encontró texto en la portada. Escribe un término de búsqueda. || Nenhum texto encontrado na capa. Digite um termo para buscar. || Kein Text auf dem Cover gefunden. Gib einen Suchbegriff ein. || Aucun texte détecté sur la couverture. Saisissez un terme de recherche. || Tidak ada teks di sampul. Ketik kata kunci untuk mencari. || Không tìm thấy chữ trên ảnh bìa. Hãy nhập từ khóa để tìm.
cover_search_title || Find book info || 책 정보 찾기 || 書籍情報を検索 || 尋找書籍資訊 || Buscar información del libro || Buscar informações do livro || Buchinfos suchen || Chercher les infos du livre || Cari info buku || Tìm thông tin sách
cover_search_hint || Search by title or author || 책 제목이나 저자 검색어 || 書名や著者で検索 || 輸入書名或作者 || Buscar por título o autor || Buscar por título ou autor || Nach Titel oder Autor suchen || Rechercher par titre ou auteur || Cari judul atau penulis || Tìm theo tên sách hoặc tác giả
btn_search || Search || 검색 || 検索 || 搜尋 || Buscar || Buscar || Suchen || Rechercher || Cari || Tìm
search_no_results || No results. Edit the search term and try again, or enter the details yourself. || 검색 결과가 없어요. 검색어를 고쳐 다시 검색하거나 직접 입력해 주세요. || 検索結果がありません。検索語を変えて再検索するか、直接入力してください。 || 沒有搜尋結果。請修改關鍵字再搜尋，或直接輸入。 || Sin resultados. Cambia el término y vuelve a buscar, o introdúcelo tú mismo. || Nenhum resultado. Altere o termo e pesquise de novo, ou digite os dados. || Keine Treffer. Ändere den Suchbegriff oder trage die Angaben selbst ein. || Aucun résultat. Modifiez le terme et réessayez, ou saisissez les informations. || Tidak ada hasil. Ubah kata kunci dan cari lagi, atau isi sendiri. || Không có kết quả. Sửa từ khóa và tìm lại, hoặc tự nhập thông tin.
search_failed || Couldn’t load book info. Check your internet connection and try again. || 책 정보를 불러오지 못했어요. 인터넷 연결을 확인하고 다시 시도해 주세요. || 書籍情報を読み込めませんでした。インターネット接続を確認して再試行してください。 || 無法載入書籍資訊。請檢查網路連線後再試一次。 || No se pudo cargar la información. Comprueba la conexión a internet e inténtalo de nuevo. || Não foi possível carregar as informações. Verifique a conexão com a internet e tente novamente. || Buchinfos konnten nicht geladen werden. Prüfe die Internetverbindung und versuche es erneut. || Impossible de charger les informations. Vérifiez votre connexion internet et réessayez. || Gagal memuat info buku. Periksa koneksi internet lalu coba lagi. || Không tải được thông tin sách. Kiểm tra kết nối mạng và thử lại.
search_results_count || %1$d results || 검색 결과 %1$d권 || 検索結果 %1$d件 || 搜尋結果 %1$d 本 || %1$d resultados || %1$d resultados || %1$d Treffer || %1$d résultats || %1$d hasil || %1$d kết quả
cover_choice_title || Choose a cover || 표지 선택 || 表紙を選ぶ || 選擇封面 || Elegir portada || Escolher capa || Cover wählen || Choisir une couverture || Pilih sampul || Chọn ảnh bìa
cover_choice_msg || Use the official cover or keep your photo? || 공식 표지를 사용할까요, 찍은 사진을 그대로 사용할까요? || 公式の表紙を使いますか、撮った写真をそのまま使いますか？ || 要使用官方封面，還是保留你拍的照片？ || ¿Usar la portada oficial o mantener tu foto? || Usar a capa oficial ou manter sua foto? || Offizielles Cover verwenden oder dein Foto behalten? || Utiliser la couverture officielle ou garder votre photo ? || Pakai sampul resmi atau tetap foto Anda? || Dùng ảnh bìa chính thức hay giữ ảnh bạn chụp?
btn_use_official_cover || Use official cover || 공식 표지 사용 || 公式表紙を使う || 使用官方封面 || Usar portada oficial || Usar capa oficial || Offizielles Cover || Couverture officielle || Pakai sampul resmi || Dùng ảnh bìa chính thức
btn_keep_my_photo || Keep my photo || 내 사진 유지 || 自分の写真を使う || 保留我的照片 || Mantener mi foto || Manter minha foto || Mein Foto behalten || Garder ma photo || Pakai foto saya || Giữ ảnh của tôi
toast_book_info_applied || Book info loaded || 책 정보를 불러왔어요 || 書籍情報を読み込みました || 已載入書籍資訊 || Información cargada || Informações carregadas || Buchinfos geladen || Informations chargées || Info buku dimuat || Đã tải thông tin sách
cover_download_failed || Couldn’t download the official cover. The book details are kept. || 공식 표지를 내려받지 못했어요. 입력한 정보는 그대로예요. || 公式表紙をダウンロードできませんでした。入力した情報はそのままです。 || 無法下載官方封面。輸入的資訊會保留。 || No se pudo descargar la portada oficial. Los datos se mantienen. || Não foi possível baixar a capa oficial. Os dados foram mantidos. || Offizielles Cover konnte nicht geladen werden. Die Angaben bleiben erhalten. || Impossible de télécharger la couverture officielle. Les informations sont conservées. || Gagal mengunduh sampul resmi. Info buku tetap tersimpan. || Không tải được ảnh bìa chính thức. Thông tin sách vẫn được giữ.
isbn_not_found || No matching book found. Try searching with a cover photo or enter the details yourself. || 일치하는 책 정보를 찾지 못했어요. 표지 사진 검색이나 직접 입력을 이용해 주세요 || 一致する書籍が見つかりませんでした。表紙写真での検索や直接入力をご利用ください || 找不到符合的書籍資訊。請改用封面照片搜尋或直接輸入 || No se encontró el libro. Prueba con la foto de portada o introdúcelo tú mismo. || Livro não encontrado. Tente pela foto da capa ou digite os dados. || Kein passendes Buch gefunden. Nutze die Coverfotosuche oder trage die Angaben selbst ein. || Aucun livre trouvé. Essayez avec la photo de couverture ou saisissez les informations. || Buku yang cocok tidak ditemukan. Coba cari dengan foto sampul atau isi sendiri. || Không tìm thấy sách phù hợp. Hãy thử tìm bằng ảnh bìa hoặc tự nhập thông tin.
isbn_looking_up || Looking up book info… || 책 정보를 불러오는 중… || 書籍情報を読み込み中… || 正在載入書籍資訊… || Cargando información del libro… || Carregando informações do livro… || Buchinfos werden geladen… || Chargement des informations… || Memuat info buku… || Đang tải thông tin sách…
btn_retry || Retry || 다시 시도 || 再試行 || 重試 || Reintentar || Tentar novamente || Erneut versuchen || Réessayer || Coba lagi || Thử lại
btn_manual_input || Enter manually || 직접 입력 || 直接入力 || 直接輸入 || Introducir manualmente || Digitar manualmente || Selbst eingeben || Saisir manuellement || Isi manual || Tự nhập
btn_ok || OK || 확인 || 確認 || 確定 || Aceptar || OK || OK || OK || OK || OK
camera_permission_title || Camera permission needed || 카메라 권한이 필요해요 || カメラの権限が必要です || 需要相機權限 || Se necesita permiso de cámara || Permissão de câmera necessária || Kameraberechtigung nötig || Autorisation caméra requise || Izin kamera diperlukan || Cần quyền máy ảnh
camera_permission_msg || Camera access is used only for taking cover photos and scanning ISBN barcodes. You can pick a photo from your album or turn on the permission in Settings. || 카메라 권한은 책 표지 촬영과 ISBN 바코드 스캔에만 사용돼요. 앨범에서 사진을 고르거나 설정에서 권한을 켤 수 있어요. || カメラの権限は表紙の撮影とISBNバーコードのスキャンにのみ使われます。アルバムから写真を選ぶか、設定で権限をオンにできます。 || 相機權限僅用於拍攝封面與掃描 ISBN 條碼。你也可以從相簿選擇照片，或在設定中開啟權限。 || El permiso de cámara solo se usa para tomar fotos de portada y escanear códigos ISBN. Puedes elegir una foto del álbum o activar el permiso en Ajustes. || A permissão de câmera é usada só para tirar fotos de capa e ler códigos ISBN. Você pode escolher uma foto do álbum ou ativar a permissão nas Configurações. || Die Kameraberechtigung wird nur für Coverfotos und ISBN-Barcodes verwendet. Du kannst ein Foto aus dem Album wählen oder die Berechtigung in den Einstellungen aktivieren. || L’accès à la caméra sert uniquement à prendre les couvertures et à scanner les codes ISBN. Vous pouvez choisir une photo dans l’album ou activer l’autorisation dans les Paramètres. || Izin kamera hanya dipakai untuk mengambil foto sampul dan memindai barcode ISBN. Anda bisa memilih foto dari album atau mengaktifkan izin di Pengaturan. || Quyền máy ảnh chỉ dùng để chụp ảnh bìa và quét mã vạch ISBN. Bạn có thể chọn ảnh từ thư viện hoặc bật quyền trong Cài đặt.
btn_open_settings || Open settings || 설정 열기 || 設定を開く || 開啟設定 || Abrir ajustes || Abrir configurações || Einstellungen öffnen || Ouvrir les paramètres || Buka pengaturan || Mở cài đặt
scan_title || Scan barcode (ISBN) || 바코드(ISBN) 스캔 || バーコード(ISBN)スキャン || 掃描條碼(ISBN) || Escanear código (ISBN) || Ler código de barras (ISBN) || Barcode (ISBN) scannen || Scanner le code-barres (ISBN) || Pindai barcode (ISBN) || Quét mã vạch (ISBN)
scan_hint || Point the camera at the ISBN barcode on the back of the book || 책 뒷면의 ISBN 바코드를 사각형 안에 비춰 주세요 || 本の裏表紙にあるISBNバーコードを枠内に写してください || 將書本背面上的 ISBN 條碼對準畫面 || Apunta la cámara al código ISBN de la contraportada || Aponte a câmera para o código ISBN na contracapa || Richte die Kamera auf den ISBN-Barcode auf der Buchrückseite || Visez le code ISBN au dos du livre || Arahkan kamera ke barcode ISBN di belakang buku || Hướng máy ảnh vào mã vạch ISBN ở mặt sau sách
scan_manual_hint || Enter ISBN manually (13 digits) || ISBN 직접 입력 (13자리) || ISBNを直接入力（13桁） || 直接輸入 ISBN（13 碼） || Introducir ISBN manualmente (13 dígitos) || Digitar ISBN manualmente (13 dígitos) || ISBN selbst eingeben (13 Ziffern) || Saisir l’ISBN manuellement (13 chiffres) || Isi ISBN manual (13 digit) || Nhập ISBN thủ công (13 chữ số)
scan_invalid_isbn || That isn’t a valid ISBN. Please check the digits. || ISBN 형식이 아니에요. 숫자를 다시 확인해 주세요. || ISBNの形式ではありません。数字を確認してください。 || 這不是有效的 ISBN。請再確認數字。 || No es un ISBN válido. Revisa los dígitos. || Não é um ISBN válido. Confira os dígitos. || Das ist keine gültige ISBN. Bitte prüfe die Ziffern. || Ce n’est pas un ISBN valide. Vérifiez les chiffres. || Bukan ISBN yang valid. Periksa kembali angkanya. || Không phải ISBN hợp lệ. Hãy kiểm tra lại các chữ số.
cover_save_failed || Couldn’t save the photo. Please try again. || 사진을 저장하지 못했어요. 다시 시도해 주세요. || 写真を保存できませんでした。もう一度お試しください。 || 無法儲存照片。請再試一次。 || No se pudo guardar la foto. Inténtalo de nuevo. || Não foi possível salvar a foto. Tente novamente. || Foto konnte nicht gespeichert werden. Bitte erneut versuchen. || Impossible d’enregistrer la photo. Veuillez réessayer. || Gagal menyimpan foto. Silakan coba lagi. || Không lưu được ảnh. Vui lòng thử lại.
scan_camera_unavailable || Couldn’t open the camera. Please enter the ISBN manually. || 카메라를 열 수 없어요. ISBN을 직접 입력해 주세요. || カメラを開けませんでした。ISBNを直接入力してください。 || 無法開啟相機。請直接輸入 ISBN。 || No se pudo abrir la cámara. Introduce el ISBN manualmente. || Não foi possível abrir a câmera. Digite o ISBN manualmente. || Kamera konnte nicht geöffnet werden. Bitte gib die ISBN selbst ein. || Impossible d’ouvrir la caméra. Saisissez l’ISBN manuellement. || Gagal membuka kamera. Silakan isi ISBN manual. || Không mở được máy ảnh. Vui lòng nhập ISBN thủ công.
book_search_section || Search online by title or author || 제목·저자로 책 찾기 || 書名・著者で本を検索 || 用書名或作者找書 || Buscar en línea por título o autor || Buscar online por título ou autor || Online nach Titel oder Autor suchen || Rechercher en ligne par titre ou auteur || Cari buku online dengan judul atau penulis || Tìm sách trực tuyến theo tên sách hoặc tác giả
book_search_query_hint || Enter a book title or author || 책 제목 또는 저자 이름 입력 || 書名または著者名を入力 || 輸入書名或作者 || Escribe el título o el autor || Digite o título ou o autor || Titel oder Autor eingeben || Saisissez un titre ou un auteur || Masukkan judul atau penulis || Nhập tên sách hoặc tác giả
search_scope_all || All || 전체 || すべて || 全部 || Todo || Tudo || Alle || Tout || Semua || Tất cả
search_scope_title || Title || 제목 || 書名 || 書名 || Título || Título || Titel || Titre || Judul || Tên sách
search_scope_author || Author || 저자 || 著者 || 作者 || Autor || Autor || Autor || Auteur || Penulis || Tác giả
search_empty_query || Please enter a title or author to search || 검색할 제목이나 저자를 입력해 주세요 || 検索する書名または著者を入力してください || 請輸入要搜尋的書名或作者 || Escribe un título o autor para buscar || Digite um título ou autor para buscar || Bitte Titel oder Autor zum Suchen eingeben || Saisissez un titre ou un auteur à rechercher || Masukkan judul atau penulis untuk dicari || Hãy nhập tên sách hoặc tác giả để tìm
btn_search_title_author || Search by title·author || 제목·저자로 검색 || 書名・著者で検索 || 用書名·作者搜尋 || Buscar por título y autor || Buscar por título e autor || Nach Titel und Autor suchen || Rechercher par titre et auteur || Cari judul dan penulis || Tìm theo tên sách và tác giả
scan_foreign_title || Foreign-language edition found || 다른 언어 판본을 찾았어요 || 別言語の版が見つかりました || 找到其他語言的版本 || Se encontró una edición en otro idioma || Encontrada uma edição em outro idioma || Ausgabe in einer anderen Sprache gefunden || Édition dans une autre langue trouvée || Ditemukan edisi berbahasa lain || Đã tìm thấy bản ngôn ngữ khác
scan_foreign_msg || %1$s edition. Search by title or author to find a Korean edition. || %1$s 판본이에요. 제목이나 저자로 한국어판을 찾아볼까요? || 「%1$s」の版です。書名や著者で韓国語版を探しますか？ || 這是「%1$s」版本。要用書名或作者尋找韓文版嗎？ || Es la edición「%1$s」. ¿Buscamos una edición en coreano por título o autor? || É a edição「%1$s」. Quer procurar uma edição em coreano por título ou autor? || Ausgabe „%1$s“. Nach Titel oder Autor nach einer koreanischen Ausgabe suchen? || Édition « %1$s ». Chercher une édition coréenne par titre ou auteur ? || Ini edisi「%1$s」. Cari edisi Korea lewat judul atau penulis? || Đây là bản「%1$s」. Tìm bản tiếng Hàn theo tên sách hoặc tác giả nhé?
btn_search_korean_edition || Find Korean edition || 한국어판 검색 || 韓国語版を検索 || 尋找韓文版 || Buscar edición en coreano || Buscar edição em coreano || Koreanische Ausgabe suchen || Chercher une édition coréenne || Cari edisi Korea || Tìm bản tiếng Hàn
btn_use_this_info || Use this info || 이 정보 사용 || この情報を使う || 使用此資訊 || Usar esta información || Usar estas informações || Diese Infos verwenden || Utiliser ces infos || Pakai info ini || Dùng thông tin này
settings_section_share || Share & more || 공유 · 더 알아보기 || 共有・もっと見る || 分享·更多 || Compartir y más || Compartilhar e mais || Teilen & mehr || Partager et plus || Bagikan & lainnya || Chia sẻ & thêm
settings_share_app || Share this app || 앱 공유하기 || アプリを共有 || 分享應用程式 || Compartir la app || Compartilhar o app || App teilen || Partager l’application || Bagikan aplikasi || Chia sẻ ứng dụng
settings_share_app_desc || Tell friends about Simple Reading Log || 친구에게 초간단독서기록을 알려 주세요 || 友達にシンプル読書記録を紹介 || 告訴朋友這款簡易閱讀紀錄 || Cuéntales a tus amigos sobre Simple Reading Log || Conte aos amigos sobre o Registro de Leitura Simples || Freunden vom Einfachen Lesetagebuch erzählen || Parlez du Journal de Lecture Simple à vos amis || Beri tahu teman tentang Catatan Baca Sederhana || Giới thiệu Sổ Đọc Sách Đơn Giản cho bạn bè
share_app_text || %1$s — a simple reading log app with no sign-up.\n%2$s || %1$s — 가입 없이 쓰는 가장 가벼운 독서기록 앱\n%2$s || %1$s — 登録不要のシンプルな読書記録アプリ\n%2$s || %1$s — 免註冊的簡易閱讀紀錄應用程式\n%2$s || %1$s — una app sencilla de registro de lectura sin registro.\n%2$s || %1$s — um app simples de registro de leitura sem cadastro.\n%2$s || %1$s – eine einfache Lesetagebuch-App ohne Anmeldung.\n%2$s || %1$s — une appli simple de journal de lecture sans inscription.\n%2$s || %1$s — aplikasi catatan baca sederhana tanpa daftar.\n%2$s || %1$s — ứng dụng ghi chép đọc sách đơn giản, không cần đăng ký.\n%2$s
settings_more_apps || More apps by the developer || 개발자의 다른 앱 보기 || 開発者の他のアプリを見る || 查看開發者的其他應用程式 || Ver otras apps del desarrollador || Ver outros apps do desenvolvedor || Weitere Apps des Entwicklers || Voir les autres applis du développeur || Lihat aplikasi lain dari pengembang || Xem các ứng dụng khác của nhà phát triển
settings_more_apps_desc || Browse other apps made by the developer || 개발자가 만든 다른 앱을 둘러보세요 || 開発者が作った他のアプリを見てみましょう || 瀏覽開發者的其他作品 || Explora otras apps creadas por el desarrollador || Veja outros apps feitos pelo desenvolvedor || Andere Apps des Entwicklers entdecken || Découvrez d’autres applis du développeur || Jelajahi aplikasi lain buatan pengembang || Khám phá các ứng dụng khác của nhà phát triển
isbn_korean_not_found || Could not find Korean book details. Please check the text on the cover or enter the details manually. || 한글 책 정보를 찾지 못했어요. 표지 글자를 먼저 확인하거나 직접 입력해 주세요. || 韓国語の書籍情報が見つかりませんでした。表紙の文字を確認するか、直接入力してください。 || 找不到韓文書籍資訊。請先確認封面文字，或直接輸入。 || No se encontraron datos del libro en coreano. Revisa el texto de la portada o introdúcelos manualmente. || Não encontramos os dados do livro em coreano. Confira o texto da capa ou preencha manualmente. || Koreanische Buchdaten wurden nicht gefunden. Bitte prüfe den Text auf dem Cover oder gib die Daten manuell ein. || Impossible de trouver les informations du livre en coréen. Vérifiez le texte de la couverture ou saisissez-les manuellement. || Info buku berbahasa Korea tidak ditemukan. Periksa teks sampul atau isi secara manual. || Không tìm thấy thông tin sách tiếng Hàn. Hãy kiểm tra chữ trên bìa hoặc nhập thủ công.
settings_section_book_search || Book search || 도서 검색 || 書籍検索 || 書籍搜尋 || Búsqueda de libros || Busca de livros || Buchsuche || Recherche de livres || Pencarian buku || Tìm sách
settings_nl_key || National Library of Korea ISBN API key || 국립중앙도서관 ISBN API 인증키 || 国立中央図書館 ISBN API キー || 國立中央圖書館 ISBN API 金鑰 || Clave API de ISBN de la Biblioteca Nacional de Corea || Chave API de ISBN da Biblioteca Nacional da Coreia || ISBN-API-Schlüssel der Nationalbibliothek Korea || Clé API ISBN de la Bibliothèque nationale de Corée || Kunci API ISBN Perpustakaan Nasional Korea || Khóa API ISBN Thư viện Quốc gia Hàn Quốc
settings_nl_key_set || Set || 설정됨 || 設定済み || 已設定 || Configurada || Configurada || Gesetzt || Définie || Terpasang || Đã đặt
settings_nl_key_unset || Not set || 설정 안 됨 || 未設定 || 未設定 || Sin configurar || Não configurada || Nicht gesetzt || Non définie || Belum diatur || Chưa đặt
settings_nl_key_desc || Optional · Stored only on this device. When set, Korean book lookups check the National Library of Korea ISBN catalog first. || 선택 사항 · 입력한 인증키는 이 기기에만 저장돼요. 설정하면 한국어 책 조회에서 국립중앙도서관 ISBN 서지정보를 먼저 확인해요. || 任意 · 入力したキーはこの端末にのみ保存されます。設定すると韓国語の書籍検索で国立中央図書館の ISBN 書誌情報を先に確認します。 || 選填 · 輸入的金鑰只儲存在本裝置。設定後，韓文書籍查詢會優先查詢國立中央圖書館 ISBN 書目資訊。 || Opcional · Se guarda solo en este dispositivo. Si la configuras, la búsqueda de libros en coreano consulta primero el catálogo ISBN de la Biblioteca Nacional de Corea. || Opcional · Fica salva só neste aparelho. Se definida, a busca de livros em coreano consulta primeiro o catálogo ISBN da Biblioteca Nacional da Coreia. || Optional · Wird nur auf diesem Gerät gespeichert. Wenn gesetzt, prüft die koreanische Buchsuche zuerst den ISBN-Katalog der Nationalbibliothek Korea. || Facultatif · Enregistrée uniquement sur cet appareil. Si définie, la recherche de livres coréens consulte d’abord le catalogue ISBN de la Bibliothèque nationale de Corée. || Opsional · Hanya tersimpan di perangkat ini. Jika diatur, pencarian buku Korea memeriksa katalog ISBN Perpustakaan Nasional Korea lebih dulu. || Tùy chọn · Chỉ lưu trên thiết bị này. Khi đặt, tra cứu sách tiếng Hàn sẽ xem mục lục ISBN của Thư viện Quốc gia Hàn Quốc trước.
settings_nl_key_dialog_title || National Library of Korea API key || 국립중앙도서관 API 인증키 || 国立中央図書館 API キー || 國立中央圖書館 API 金鑰 || Clave API de la Biblioteca Nacional de Corea || Chave API da Biblioteca Nacional da Coreia || API-Schlüssel der Nationalbibliothek Korea || Clé API de la Bibliothèque nationale de Corée || Kunci API Perpustakaan Nasional Korea || Khóa API Thư viện Quốc gia Hàn Quốc
settings_nl_key_hint || Paste your API key || 발급받은 인증키를 붙여넣으세요 || 発行された認証キーを貼り付けてください || 請貼上取得的 API 金鑰 || Pega tu clave API || Cole sua chave API || API-Schlüssel einfügen || Collez votre clé API || Tempel kunci API Anda || Dán khóa API của bạn
settings_nl_key_clear || Clear key || 인증키 지우기 || キーを消去 || 清除金鑰 || Borrar clave || Limpar chave || Schlüssel löschen || Effacer la clé || Hapus kunci || Xóa khóa
toast_nl_key_saved || API key saved || 인증키를 저장했어요 || API キーを保存しました || 已儲存 API 金鑰 || Clave API guardada || Chave API salva || API-Schlüssel gespeichert || Clé API enregistrée || Kunci API disimpan || Đã lưu khóa API
toast_nl_key_cleared || API key cleared || 인증키를 지웠어요 || API キーを消去しました || 已清除 API 金鑰 || Clave API borrada || Chave API limpa || API-Schlüssel gelöscht || Clé API effacée || Kunci API dihapus || Đã xóa khóa API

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
