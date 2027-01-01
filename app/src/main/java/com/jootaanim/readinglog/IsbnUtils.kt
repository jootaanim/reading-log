package com.jootaanim.readinglog

/**
 * ISBN-10 / ISBN-13 검증·정규화 도구.
 *
 * - 바코드 스캐너(EAN-13 · EAN-8 · CODE-128), 직접 입력, OCR 텍스트에서 ISBN 을 찾아
 *   항상 하이픈 없는 ISBN-13 문자열(978/979 로 시작)로 맞춘다.
 * - 880 접두사(도서가 아닌 일반 상품 바코드)처럼 ISBN 이 아닌 EAN-13 은 거부한다.
 */
object IsbnUtils {

    /** 하이픈·공백을 지우고 대문자 X 만 남긴다. 예: "978-89-364-3412-0" → "9788936434120" */
    fun normalize(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim().uppercase()) {
            if (ch in '0'..'9' || ch == 'X') sb.append(ch)
        }
        return sb.toString()
    }

    fun isValidIsbn13(raw: String): Boolean {
        val s = normalize(raw)
        if (s.length != 13) return false
        if (!s.all { it in '0'..'9' }) return false
        if (!(s.startsWith("978") || s.startsWith("979"))) return false
        var sum = 0
        for (i in 0..11) {
            val d = s[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        val check = (10 - sum % 10) % 10
        return check == s[12] - '0'
    }

    fun isValidIsbn10(raw: String): Boolean {
        val s = normalize(raw)
        if (s.length != 10) return false
        if (!s.take(9).all { it in '0'..'9' }) return false
        if (!(s[9] in '0'..'9' || s[9] == 'X')) return false
        var sum = 0
        for (i in 0..9) {
            val v = if (i == 9 && s[i] == 'X') 10 else s[i] - '0'
            sum += v * (10 - i)
        }
        return sum % 11 == 0
    }

    fun isValid(raw: String): Boolean = isValidIsbn13(raw) || isValidIsbn10(raw)

    /** ISBN-10 이면 ISBN-13 으로 바꾸고, 아니면 null. */
    fun toIsbn13(raw: String): String? {
        val s = normalize(raw)
        if (isValidIsbn13(s)) return s
        if (!isValidIsbn10(s)) return null
        val core = "978" + s.substring(0, 9)
        var sum = 0
        for (i in 0..11) {
            val d = core[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        val check = (10 - sum % 10) % 10
        return core + check
    }

    /**
     * 한국 도서 ISBN 여부 — ISBN-13 으로 맞췄을 때 978-89(97889…) 또는 979-11(97911…) 접두사.
     * 예: 9788934972464 → true, 9791162540640 → true, 9780062316097 → false
     */
    fun isKoreanIsbn(raw: String): Boolean {
        val s = toIsbn13(raw) ?: return false
        return s.startsWith("97889") || s.startsWith("97911")
    }

    private val PLAIN_RUN = Regex("(?<![0-9X])(?:97[89][0-9]{10}|[0-9]{9}[0-9X])(?![0-9X])")
    private val SPACED_RUN = Regex("[0-9][0-9\\- ]{8,18}[0-9X]")

    /**
     * 자유 텍스트(바코드 원문·OCR 문장·붙여넣은 문장)에서 첫 번째 유효한 ISBN 을 ISBN-13 으로 꺼낸다.
     * 예: "ISBN 978-89-364-3412-0" → "9788936434120"
     */
    fun extract(raw: String): String? {
        if (raw.isBlank()) return null
        toIsbn13(raw)?.let { return it }
        val upper = raw.uppercase()
        for (m in PLAIN_RUN.findAll(upper)) {
            toIsbn13(m.value)?.let { return it }
        }
        for (m in SPACED_RUN.findAll(upper)) {
            toIsbn13(m.value)?.let { return it }
        }
        return null
    }
}
