package com.nova.assistente

import java.util.Calendar

/**
 * Entende datas e horas em português: "amanhã às 15h", "sexta 10:30", "daqui a 2 horas", "dia 20 de janeiro",
 * "toda segunda às 8". Recebe o texto sem acentos. Código puro, sem Android.
 */
object AgendaParse {

    class Result(val time: Long, val hasTime: Boolean, val hasDate: Boolean, val repeat: String, val cuts: List<IntRange>)

    private val WEEK = mapOf(
        "domingo" to Calendar.SUNDAY, "segunda" to Calendar.MONDAY, "terca" to Calendar.TUESDAY, "quarta" to Calendar.WEDNESDAY,
        "quinta" to Calendar.THURSDAY, "sexta" to Calendar.FRIDAY, "sabado" to Calendar.SATURDAY
    )
    private val MONTHS = listOf("janeiro", "fevereiro", "marco", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
    private val NUM = mapOf(
        "um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "tres" to 3, "quatro" to 4, "cinco" to 5, "seis" to 6, "sete" to 7,
        "oito" to 8, "nove" to 9, "dez" to 10, "quinze" to 15, "vinte" to 20, "trinta" to 30, "quarenta" to 40
    )

    private fun num(s: String): Int? = s.toIntOrNull() ?: NUM[s]

    private val REL = Regex("\\b(?:daqui (?:a )?|em )(\\d+|um|uma|dois|duas|tres|quatro|cinco|seis|sete|oito|nove|dez|quinze|vinte|trinta|quarenta|meia|meio) ?(minutos?|min|horas?|dias?|semanas?)?(?: e meia)?\\b")
    private val REL_HALF = Regex("\\b(?:daqui (?:a )?|em )meia hora\\b")
    private val TODAY = Regex("\\bhoje\\b")
    private val TOMORROW = Regex("\\bdepois de amanha\\b|\\bamanha\\b")
    private val WEEKDAY = Regex("\\b(?:toda |todo |todas |todos os |na |no |nesta |neste |proxima |proximo |essa |esse |de )?(domingo|segunda|terca|quarta|quinta|sexta|sabado)(?: feira)?\\b")
    private val DAYMONTH = Regex("\\b(?:dia )?(\\d{1,2}) de (janeiro|fevereiro|marco|abril|maio|junho|julho|agosto|setembro|outubro|novembro|dezembro)(?: de (\\d{4}))?\\b")
    private val DAYNUM = Regex("\\bdia (\\d{1,2})\\b")
    private val SLASH = Regex("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{2,4}))?\\b")
    private val NOON = Regex("\\bmeio ?dia\\b")
    private val MIDNIGHT = Regex("\\bmeia ?noite\\b")
    private val HM = Regex("\\b(?:as |a )?(\\d{1,2})(?::|h| ?horas?)(\\d{2})?\\b")
    private val HALF = Regex("\\b(?:as |a )?(\\d{1,2}) e (meia|quinze|quarenta e cinco|\\d{2})\\b")
    private val ASN = Regex("\\bas (\\d{1,2})\\b")
    private val PART = Regex("\\b(?:da|de|a|pela|na) (manha|tarde|noite|madrugada)\\b")
    private val REPEAT_DAILY = Regex("\\b(?:todo dia|todos os dias|diariamente|todo santo dia)\\b")
    private val REPEAT_WEEK = Regex("\\b(?:toda semana|semanalmente)\\b")

    fun parse(n: String, now: Calendar): Result? {
        val cuts = ArrayList<IntRange>()
        fun take(re: Regex): MatchResult? { val m = re.find(n) ?: return null; cuts.add(m.range); return m }
        val cal = now.clone() as Calendar
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)

        // ---- "daqui a 2 horas" ----
        take(REL_HALF)?.let { cal.add(Calendar.MINUTE, 30); return Result(cal.timeInMillis, true, false, "", cuts) }
        REL.find(n)?.let { m ->
            val k = if (m.groupValues[1] == "meia" || m.groupValues[1] == "meio") null else num(m.groupValues[1])
            val unit = m.groupValues[2]
            if (k != null && unit.isNotEmpty()) {
                cuts.add(m.range)
                when {
                    unit.startsWith("min") -> cal.add(Calendar.MINUTE, k)
                    unit.startsWith("hora") -> { cal.add(Calendar.HOUR_OF_DAY, k); if (m.value.endsWith("e meia")) cal.add(Calendar.MINUTE, 30) }
                    unit.startsWith("dia") -> { cal.add(Calendar.DAY_OF_YEAR, k); return finishDate(cal, n, cuts, "", dateOnly = true) }
                    else -> { cal.add(Calendar.DAY_OF_YEAR, 7 * k); return finishDate(cal, n, cuts, "", dateOnly = true) }
                }
                return Result(cal.timeInMillis, true, false, "", cuts)
            }
        }

        var repeat = ""
        var hasDate = false
        take(REPEAT_DAILY)?.let { repeat = "daily" }
        take(REPEAT_WEEK)?.let { repeat = "weekly" }

        // ---- data ----
        val base = now.clone() as Calendar
        base.set(Calendar.HOUR_OF_DAY, 0); base.set(Calendar.MINUTE, 0); base.set(Calendar.SECOND, 0); base.set(Calendar.MILLISECOND, 0)
        var day = base.clone() as Calendar
        when {
            take(DAYMONTH)?.let { m ->
                val d = m.groupValues[1].toInt()
                val mo = MONTHS.indexOf(m.groupValues[2])
                val y = m.groupValues[3].toIntOrNull()
                day = base.clone() as Calendar
                day.set(Calendar.DAY_OF_MONTH, 1)
                day.set(Calendar.MONTH, mo)
                if (y != null) day.set(Calendar.YEAR, y)
                day.set(Calendar.DAY_OF_MONTH, d.coerceAtMost(day.getActualMaximum(Calendar.DAY_OF_MONTH)))
                if (y == null && day.before(base)) day.add(Calendar.YEAR, 1)
                hasDate = true
            } != null -> {}
            take(SLASH)?.let { m ->
                val d = m.groupValues[1].toInt()
                val mo = m.groupValues[2].toInt() - 1
                var y = m.groupValues[3].toIntOrNull()
                if (mo !in 0..11 || d !in 1..31) { cuts.removeAt(cuts.size - 1); return@let null }
                if (y != null && y < 100) y += 2000
                day = base.clone() as Calendar
                day.set(Calendar.DAY_OF_MONTH, 1)
                day.set(Calendar.MONTH, mo)
                if (y != null) day.set(Calendar.YEAR, y)
                day.set(Calendar.DAY_OF_MONTH, d.coerceAtMost(day.getActualMaximum(Calendar.DAY_OF_MONTH)))
                if (y == null && day.before(base)) day.add(Calendar.YEAR, 1)
                hasDate = true
                m
            } != null -> {}
            take(DAYNUM)?.let { m ->
                val d = m.groupValues[1].toInt()
                day = base.clone() as Calendar
                day.set(Calendar.DAY_OF_MONTH, 1)
                day.set(Calendar.DAY_OF_MONTH, d.coerceAtMost(day.getActualMaximum(Calendar.DAY_OF_MONTH)))
                if (day.before(base)) { day.set(Calendar.DAY_OF_MONTH, 1); day.add(Calendar.MONTH, 1); day.set(Calendar.DAY_OF_MONTH, d.coerceAtMost(day.getActualMaximum(Calendar.DAY_OF_MONTH))) }
                hasDate = true
            } != null -> {}
            take(TOMORROW)?.let { m ->
                day.add(Calendar.DAY_OF_YEAR, if (m.value.startsWith("depois")) 2 else 1); hasDate = true
            } != null -> {}
            take(TODAY) != null -> hasDate = true
            else -> {
                val m = WEEKDAY.find(n)
                if (m != null) {
                    cuts.add(m.range)
                    val target = WEEK[m.groupValues[1]]!!
                    var add = (target - day.get(Calendar.DAY_OF_WEEK) + 7) % 7
                    val every = m.value.startsWith("toda") || m.value.startsWith("todo")
                    if (add == 0 && !every) add = 7
                    day.add(Calendar.DAY_OF_YEAR, add)
                    if (m.value.startsWith("toda") || m.value.startsWith("todo")) repeat = if (repeat.isEmpty()) "weekly" else repeat
                    hasDate = true
                }
            }
        }

        // ---- hora ----
        var hour = -1
        var minute = 0
        if (take(NOON) != null) hour = 12
        else if (take(MIDNIGHT) != null) hour = 0
        else {
            val h = take(HALF)
            if (h != null) {
                hour = h.groupValues[1].toInt()
                minute = when (val t = h.groupValues[2]) { "meia" -> 30; "quinze" -> 15; "quarenta e cinco" -> 45; else -> t.toInt() }
            } else {
                val m = HM.find(n)
                if (m != null && m.groupValues[1].toInt() in 0..24) {
                    cuts.add(m.range)
                    hour = m.groupValues[1].toInt()
                    minute = m.groupValues[2].toIntOrNull() ?: 0
                } else {
                    val a = ASN.find(n)
                    if (a != null && a.groupValues[1].toInt() in 0..24) { cuts.add(a.range); hour = a.groupValues[1].toInt() }
                }
            }
        }
        val part = PART.find(n)
        if (part != null) cuts.add(part.range)
        val p = part?.groupValues?.get(1)
        if (hour >= 0) {
            if ((p == "tarde" || p == "noite") && hour in 1..11) hour += 12
            if (p == "manha" && hour == 12) hour = 0
            if (p == "noite" && hour == 12) hour = 0
            if (p == "madrugada" && hour == 12) hour = 0
        } else if (p != null) {
            hour = when (p) { "manha" -> 9; "tarde" -> 15; "noite" -> 20; else -> 3 }
        }
        if (hour > 23 || minute > 59) return null
        val hasTime = hour >= 0
        if (!hasTime && !hasDate && repeat.isEmpty()) return null
        if (!hasTime) hour = 9

        day.set(Calendar.HOUR_OF_DAY, hour); day.set(Calendar.MINUTE, minute)
        if (hasDate && repeat == "weekly" && day.timeInMillis <= now.timeInMillis) day.add(Calendar.DAY_OF_YEAR, 7)
        if (!hasDate) {
            // só a hora: hoje se ainda não passou, senão amanhã
            if (day.timeInMillis <= now.timeInMillis) day.add(Calendar.DAY_OF_YEAR, 1)
        }
        return Result(day.timeInMillis, hasTime, hasDate, repeat, cuts)
    }

    private fun finishDate(cal: Calendar, n: String, cuts: ArrayList<IntRange>, repeat: String, dateOnly: Boolean): Result {
        // "daqui a 2 dias às 15h": mantém a data calculada e ajusta a hora se houver
        val rest = StringBuilder(n)
        for (c in cuts) for (i in c) if (i < rest.length) rest.setCharAt(i, ' ')
        val m = HM.find(rest.toString())
        var hasTime = false
        if (m != null && m.groupValues[1].toInt() in 0..23) {
            cuts.add(m.range)
            cal.set(Calendar.HOUR_OF_DAY, m.groupValues[1].toInt()); cal.set(Calendar.MINUTE, m.groupValues[2].toIntOrNull() ?: 0)
            hasTime = true
        } else if (dateOnly) { cal.set(Calendar.HOUR_OF_DAY, 9); cal.set(Calendar.MINUTE, 0) }
        return Result(cal.timeInMillis, hasTime, true, repeat, cuts)
    }

    /** Tira do texto original os pedaços que eram data e hora, e limpa as palavras de ligação. */
    fun title(original: String, cuts: List<IntRange>): String {
        val sb = StringBuilder(original)
        for (c in cuts) for (i in c) if (i < sb.length) sb.setCharAt(i, '\u0001')
        var s = sb.toString().replace('\u0001', ' ')
        s = s.replace(Regex("\\s+"), " ").trim()
        s = s.replace(Regex("^(?:(?:me )?(?:lembr\\w*|avis\\w*|anot\\w*|marq\\w+|marc\\w+|agend\\w+)(?:-me)?\\s+)+", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("^(?:de |do |da |dos |das |que |para |pra |um |uma |o |a |compromisso |evento )+", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("(?:\\s+(?:as|a|de|para|pra|em|no|na|do|da|e|que))+$", RegexOption.IGNORE_CASE), "")
        return s.trim().trim(',', '.').trim()
    }

    fun fmt(time: Long, now: Calendar): String {
        val c = Calendar.getInstance(); c.timeInMillis = time
        val d0 = (now.clone() as Calendar).also { it.set(Calendar.HOUR_OF_DAY, 0); it.set(Calendar.MINUTE, 0); it.set(Calendar.SECOND, 0); it.set(Calendar.MILLISECOND, 0) }
        val d1 = (c.clone() as Calendar).also { it.set(Calendar.HOUR_OF_DAY, 0); it.set(Calendar.MINUTE, 0); it.set(Calendar.SECOND, 0); it.set(Calendar.MILLISECOND, 0) }
        val diff = Math.round((d1.timeInMillis - d0.timeInMillis) / 86400000.0).toInt()
        val names = arrayOf("domingo", "segunda-feira", "terça-feira", "quarta-feira", "quinta-feira", "sexta-feira", "sábado")
        val day = when {
            diff == 0 -> "hoje"
            diff == 1 -> "amanhã"
            diff == 2 -> "depois de amanhã"
            diff in 3..6 -> names[c.get(Calendar.DAY_OF_WEEK) - 1]
            else -> "dia ${c.get(Calendar.DAY_OF_MONTH)} de ${MONTHS[c.get(Calendar.MONTH)]}"
        }
        return day + " às " + String.format("%d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }
}
