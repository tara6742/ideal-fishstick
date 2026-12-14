package com.nova.assistente

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Calendar
import java.util.TimeZone

/**
 * A Nova como secretária: lembretes, compromissos e mensagens de WhatsApp agendadas, com aviso por notificação,
 * resumo diário opcional e ligação com a agenda do celular (que sincroniza com o Google Agenda, se você usa).
 * Tudo fica no celular. Mensagens de WhatsApp NUNCA são enviadas sozinhas: na hora, a Nova avisa e você confirma.
 */
object NovaAgenda {

    const val ACT_FIRE = "com.nova.assistente.AGENDA_FIRE"
    const val ACT_DONE = "com.nova.assistente.AGENDA_DONE"
    const val ACT_SNOOZE = "com.nova.assistente.AGENDA_SNOOZE"
    const val ACT_SUMMARY = "com.nova.assistente.AGENDA_SUMMARY"
    private const val CHANNEL = "lembretes"
    private const val KEY = "agenda_items"

    class Item(
        val id: Long, var title: String, var time: Long, var kind: String, var repeat: String,
        var contact: String = "", var text: String = "", var wa: Boolean = false, var done: Boolean = false
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)

    @Synchronized
    private fun load(ctx: Context): MutableList<Item> {
        val out = ArrayList<Item>()
        try {
            val arr = JSONArray(prefs(ctx).getString(KEY, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Item(o.getLong("id"), o.getString("title"), o.getLong("time"), o.optString("kind", "lembrete"), o.optString("repeat", ""),
                    o.optString("contact", ""), o.optString("text", ""), o.optBoolean("wa", false), o.optBoolean("done", false)))
            }
        } catch (e: Exception) { }
        // limpa o que já passou há mais de 3 dias
        val limit = System.currentTimeMillis() - 3L * 86400000L
        out.removeAll { it.repeat.isEmpty() && it.time < limit }
        return out
    }

    @Synchronized
    private fun save(ctx: Context, list: List<Item>) {
        val arr = JSONArray()
        for (it in list) arr.put(JSONObject().put("id", it.id).put("title", it.title).put("time", it.time).put("kind", it.kind)
            .put("repeat", it.repeat).put("contact", it.contact).put("text", it.text).put("wa", it.wa).put("done", it.done))
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
    }

    fun upcoming(ctx: Context): List<Item> =
        load(ctx).filter { !it.done || it.repeat.isNotEmpty() }.sortedBy { it.time }

    // ------------------------------------------------------------------
    // Alarmes e notificações
    // ------------------------------------------------------------------

    private fun pi(ctx: Context, action: String, id: Long, extra: (Intent) -> Unit = {}): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).setAction(action).putExtra("id", id)
        extra(i)
        return PendingIntent.getBroadcast(ctx, (id % 1_000_000_000L).toInt() + action.hashCode() % 1000, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun setAlarm(ctx: Context, time: Long, p: PendingIntent) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, p)
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, p)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, p)
        }
    }

    fun schedule(ctx: Context, it: Item) {
        if (it.done && it.repeat.isEmpty()) return
        if (it.time <= System.currentTimeMillis() && it.repeat.isEmpty()) return
        setAlarm(ctx, it.time, pi(ctx, ACT_FIRE, it.id))
    }

    private fun cancel(ctx: Context, it: Item) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(ctx, ACT_FIRE, it.id))
    }

    /** Depois de reiniciar o celular ou atualizar o app: coloca os alarmes de novo. */
    fun rescheduleAll(ctx: Context) {
        val list = load(ctx)
        for (it in list) {
            if (it.repeat.isNotEmpty()) { while (it.time <= System.currentTimeMillis()) it.time = next(it.time, it.repeat) }
            schedule(ctx, it)
        }
        save(ctx, list)
        scheduleSummary(ctx)
    }

    private fun next(time: Long, repeat: String): Long {
        val c = Calendar.getInstance(); c.timeInMillis = time
        c.add(Calendar.DAY_OF_YEAR, if (repeat == "weekly") 7 else 1)
        return c.timeInMillis
    }

    private fun channel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Lembretes da Nova", NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
        })
    }

    private fun show(ctx: Context, id: Int, title: String, text: String, content: PendingIntent?, actions: List<Notification.Action> = emptyList()) {
        channel(ctx)
        val b = Notification.Builder(ctx, CHANNEL)
            .setContentTitle(title).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setAutoCancel(true)
        if (content != null) b.setContentIntent(content)
        for (a in actions) b.addAction(a)
        try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, b.build()) } catch (e: SecurityException) { }
    }

    @Suppress("DEPRECATION")
    private fun action(label: String, p: PendingIntent) = Notification.Action.Builder(android.R.drawable.ic_menu_send, label, p).build()

    private fun appIntent(ctx: Context, id: Long, extras: (Intent) -> Unit = {}): PendingIntent {
        val i = (ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        extras(i)
        return PendingIntent.getActivity(ctx, (id % 1_000_000_000L).toInt(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Hora do lembrete: avisa e, se repete, marca o próximo. */
    fun fire(ctx: Context, id: Long) {
        val list = load(ctx)
        val it = list.firstOrNull { x -> x.id == id } ?: return
        val acts = ArrayList<Notification.Action>()
        var content: PendingIntent? = appIntent(ctx, it.id)
        val text: String
        when (it.kind) {
            "zap" -> {
                text = "Hora de mandar a mensagem para ${it.contact}: \"${it.text}\". Toque aqui para abrir o WhatsApp com ela pronta."
                content = appIntent(ctx, it.id) { i -> i.putExtra("wa_name", it.contact).putExtra("wa_text", it.text) }
            }
            "compromisso" -> text = "Compromisso: ${it.title}"
            else -> text = it.title
        }
        acts.add(action("Feito", pi(ctx, ACT_DONE, it.id)))
        acts.add(action("Adiar 10 min", pi(ctx, ACT_SNOOZE, it.id)))
        val phone = prefs(ctx).getString("user_phone", "").orEmpty()
        if (it.wa && it.kind != "zap" && phone.isNotEmpty()) {
            val uri = Uri.parse("https://wa.me/$phone?text=" + Uri.encode("Lembrete: " + it.title))
            acts.add(action("Mandar no WhatsApp", PendingIntent.getActivity(ctx, (it.id % 1_000_000_000L).toInt() + 7, Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)))
        }
        show(ctx, (it.id % 1_000_000L).toInt(), if (it.kind == "zap") "Mensagem agendada" else "Lembrete da Nova", text, content, acts)
        if (it.repeat.isNotEmpty()) {
            while (it.time <= System.currentTimeMillis()) it.time = next(it.time, it.repeat)
            schedule(ctx, it)
        } else {
            it.done = true
        }
        save(ctx, list)
    }

    fun markDone(ctx: Context, id: Long) {
        val list = load(ctx)
        val it = list.firstOrNull { x -> x.id == id } ?: return
        if (it.repeat.isEmpty()) it.done = true
        save(ctx, list)
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel((id % 1_000_000L).toInt())
    }

    fun snooze(ctx: Context, id: Long, minutes: Int) {
        val list = load(ctx)
        val it = list.firstOrNull { x -> x.id == id } ?: return
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel((id % 1_000_000L).toInt())
        // adia criando um aviso único; o horário original de um lembrete que repete não muda
        val t = System.currentTimeMillis() + minutes * 60_000L
        setAlarm(ctx, t, pi(ctx, ACT_FIRE, id))
        if (it.repeat.isEmpty()) { it.time = t; it.done = false; save(ctx, list) }
    }

    fun remove(ctx: Context, id: Long) {
        val list = load(ctx)
        list.firstOrNull { it.id == id }?.let { cancel(ctx, it) }
        list.removeAll { it.id == id }
        save(ctx, list)
    }

    // ------------------------------------------------------------------
    // Resumo do dia
    // ------------------------------------------------------------------

    fun summaryHour(ctx: Context) = prefs(ctx).getInt("agenda_summary_hour", -1)

    fun scheduleSummary(ctx: Context) {
        val h = summaryHour(ctx)
        val p = PendingIntent.getBroadcast(ctx, 4242, Intent(ctx, ReminderReceiver::class.java).setAction(ACT_SUMMARY), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (h < 0) { (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(p); return }
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        setAlarm(ctx, c.timeInMillis, p)
    }

    fun fireSummary(ctx: Context) {
        show(ctx, 4242, "Bom dia! Sua agenda", dayText(ctx, 0), appIntent(ctx, 4242))
        scheduleSummary(ctx)
    }

    private fun dayBounds(offset: Int): Pair<Long, Long> {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, offset)
        val a = c.timeInMillis
        c.add(Calendar.DAY_OF_YEAR, 1)
        return Pair(a, c.timeInMillis)
    }

    private fun hm(t: Long): String { val c = Calendar.getInstance(); c.timeInMillis = t; return String.format("%d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }

    /** O que há num dia (offset 0 = hoje): itens da Nova e eventos da agenda do celular. */
    fun dayText(ctx: Context, offset: Int): String = rangeText(ctx, dayBounds(offset), if (offset == 0) "hoje" else if (offset == 1) "amanhã" else "nesse dia")

    private fun rangeText(ctx: Context, b: Pair<Long, Long>, label: String): String {
        val lines = ArrayList<Pair<Long, String>>()
        for (it in load(ctx)) {
            if (it.done && it.repeat.isEmpty()) continue
            var t = it.time
            if (it.repeat.isNotEmpty()) { // mostra a ocorrência que cai no dia
                var guard = 0
                while (t < b.first && guard++ < 400) t = next(t, it.repeat)
            }
            if (t >= b.first && t < b.second) lines.add(Pair(t, hm(t) + " " + (if (it.kind == "zap") "mensagem para ${it.contact}" else it.title)))
        }
        for (e in calendarEvents(ctx, b.first, b.second)) lines.add(e)
        if (lines.isEmpty()) return "Você não tem nada marcado $label."
        return "Você tem $label: " + lines.sortedBy { it.first }.joinToString("; ") { it.second } + "."
    }

    // ------------------------------------------------------------------
    // Agenda do celular (Google Agenda e outras, pelo provedor de calendário do Android)
    // ------------------------------------------------------------------

    fun calendarGranted(ctx: Context) =
        ctx.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
            ctx.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    private fun calendarEvents(ctx: Context, from: Long, to: Long): List<Pair<Long, String>> {
        val out = ArrayList<Pair<Long, String>>()
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return out
        try {
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, from); ContentUris.appendId(it, to) }.build()
            ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
                null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
                while (c.moveToNext() && out.size < 15) {
                    val title = c.getString(0) ?: continue
                    val begin = c.getLong(1)
                    out.add(Pair(begin, (if (c.getInt(2) == 1) "o dia todo " else hm(begin) + " ") + title + " (agenda do celular)"))
                }
            }
        } catch (e: Exception) { }
        return out
    }

    private fun calendarInsert(ctx: Context, title: String, start: Long): Boolean {
        if (!calendarGranted(ctx)) return false
        try {
            var calId = -1L
            ctx.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, arrayOf(CalendarContract.Calendars._ID),
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + " >= ? AND " + CalendarContract.Calendars.VISIBLE + " = 1", arrayOf("500"),
                CalendarContract.Calendars.IS_PRIMARY + " DESC")?.use { if (it.moveToFirst()) calId = it.getLong(0) }
            if (calId < 0) return false
            val v = ContentValues()
            v.put(CalendarContract.Events.CALENDAR_ID, calId)
            v.put(CalendarContract.Events.TITLE, title)
            v.put(CalendarContract.Events.DTSTART, start)
            v.put(CalendarContract.Events.DTEND, start + 3600_000L)
            v.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            return ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, v) != null
        } catch (e: Exception) { return false }
    }

    // ------------------------------------------------------------------
    // Comandos de voz
    // ------------------------------------------------------------------

    private val REMIND = Regex("^(?:por favor |nova )?(?:me )?(?:lembr\\w*|avis\\w*)(?:-me)?\\b|^(?:crie|criar|adicione|adicionar|novo) (?:um |uma )?lembrete\\b")
    private val MARK = Regex("^(?:por favor |nova )?(?:marque|marcar|agende|agendar)\\b|^(?:crie|criar|adicione|adicionar|novo) (?:um |uma )?(?:compromisso|evento|reuniao)\\b")
    private val QUERY = Regex("\\b(minha agenda|meus lembretes|meus compromissos|o que (eu )?(tenho|tem)|tenho (algo|compromisso|lembrete)s?|quais (sao )?(os )?(meus )?(lembretes|compromissos)|agenda de|o que (esta|ta) marcado)\\b")
    private val QUERY_HINT = Regex("\\b(agenda|hoje|amanha|lembret|compromiss|semana|marcad|dia \\d)")
    private val DELETE = Regex("\\b(apague|apaga|exclua|exclui|remova|remove|cancele|cancela|delete|limpe|limpar)\\b.*\\b(lembretes?|compromissos?|eventos?|reuniao|agendamentos?|agenda|mensagens? agendadas?)\\b")
    private val SCHED_MSG = Regex("\\b(mande|manda|mandar|envie|envia|enviar|programe|agende|agendar)\\b.*\\b(mensagem|msg|whatsapp|zap)\\b")
    private val NOT_AGENDA = Regex("\\b(alarme|timer|temporizador|app|aplicativo|site|jogo|codigo|programa|desenho|imagem|foto|funcao|musica|rota)\\b")

    private fun norm(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

    fun handle(ctx: Context, raw: String): String? {
        val orig = raw.trim().trim('.', '!', '?', ',')
        if (orig.length < 6) return null
        val n = norm(orig)
        val same = orig.length == n.length
        val src = if (same) orig else n
        val now = Calendar.getInstance()

        // meu número (para os avisos no WhatsApp)
        Regex("\\bmeu (?:numero|zap|whatsapp)(?: de (?:whatsapp|zap|telefone|celular))? (?:e|eh) (.+)$").find(n)?.let { m ->
            var d = m.groupValues[1].filter { it.isDigit() }
            if (d.length in 10..11) d = "55$d"
            if (d.length < 12) return "Não entendi o número. Diga, por exemplo: meu número é 11 91234 5678."
            prefs(ctx).edit().putString("user_phone", d).apply()
            return "Guardei seu número. Quando você pedir um lembrete com aviso no WhatsApp, vou deixar o botão para te mandar a mensagem."
        }

        // resumo diário
        if (Regex("\\b(resumo|briefing|bom dia)\\b.*\\b(diario|toda manha|todo dia|todas as manhas)\\b|\\bresumo do dia\\b").containsMatchIn(n)) {
            if (Regex("\\b(desligue|desative|cancele|pare|sem)\\b").containsMatchIn(n)) {
                prefs(ctx).edit().putInt("agenda_summary_hour", -1).apply(); scheduleSummary(ctx)
                return "Resumo diário desligado."
            }
            val h = Regex("\\bas (\\d{1,2})\\b|\\b(\\d{1,2}) ?h\\b").find(n)?.let { (it.groupValues[1].ifEmpty { it.groupValues[2] }).toInt() } ?: 8
            if (h !in 0..23) return "Não entendi a hora do resumo."
            prefs(ctx).edit().putInt("agenda_summary_hour", h).apply(); scheduleSummary(ctx)
            return "Combinado. Toda manhã, às $h horas, eu mando o resumo da sua agenda."
        }

        // consultar
        if (QUERY.containsMatchIn(n) && QUERY_HINT.containsMatchIn(n) && !NOT_AGENDA.containsMatchIn(n)) {
            val r = AgendaParse.parse(n, now)
            if (r != null && r.hasDate) {
                val d0 = Calendar.getInstance(); d0.set(Calendar.HOUR_OF_DAY, 0); d0.set(Calendar.MINUTE, 0); d0.set(Calendar.SECOND, 0); d0.set(Calendar.MILLISECOND, 0)
                val off = Math.round((r.time - d0.timeInMillis) / 86400000.0).toInt().coerceAtLeast(0)
                val b = dayBounds(off)
                return rangeText(ctx, b, AgendaParse.fmt(r.time, now).substringBefore(" às"))
            }
            if (Regex("\\bsemana\\b").containsMatchIn(n)) {
                val a = dayBounds(0).first
                return rangeText(ctx, Pair(a, a + 7 * 86400000L), "nos próximos 7 dias")
            }
            return if (Regex("\\bhoje\\b").containsMatchIn(n) || !Regex("\\b(lembretes|compromissos|agenda)\\b").containsMatchIn(n)) dayText(ctx, 0)
            else {
                val a = dayBounds(0).first
                rangeText(ctx, Pair(a, a + 7 * 86400000L), "nos próximos 7 dias")
            }
        }

        // apagar
        if (DELETE.containsMatchIn(n)) {
            val list = load(ctx)
            if (Regex("\\b(todos|todas|tudo)\\b|\\blimpe|\\blimpar").containsMatchIn(n)) {
                for (it in list) cancel(ctx, it)
                save(ctx, emptyList())
                return "Apaguei todos os lembretes e compromissos da Nova."
            }
            val words = NovaText.tokens(n.replace(DELETE, " ")).filter { it !in setOf("lembrete", "lembretes", "compromisso", "evento", "reuniao", "agendamento", "agenda") }
            val up = list.filter { !it.done || it.repeat.isNotEmpty() }
            val hit = (if (words.isEmpty()) up.maxByOrNull { it.id } else up.maxByOrNull { x -> words.count { w -> NovaText.tokens(norm(x.title + " " + x.contact)).contains(w) } }
                ?.takeIf { x -> words.any { w -> NovaText.tokens(norm(x.title + " " + x.contact)).contains(w) } })
                ?: return "Não achei esse lembrete. Diga: o que tenho na agenda, para eu listar."
            remove(ctx, hit.id)
            return "Apaguei: ${hit.title.ifBlank { "lembrete" }}."
        }

        // mensagem de WhatsApp agendada: o horário vem ANTES de "dizendo"
        if (SCHED_MSG.containsMatchIn(n) || Regex("\\b(mande|manda|envie|envia)\\b.*\\b(pro|pra|para)\\b").containsMatchIn(n)) {
            val say = Regex("\\b(dizendo|falando|escrevendo|que diga)\\b").find(n)
            if (say != null) {
                val head = n.substring(0, say.range.first)
                val r = AgendaParse.parse(head, now)
                if (r != null && (r.hasTime || r.hasDate)) {
                    val textRaw = src.substring(say.range.last + 1).trim()
                    val headSrc = src.substring(0, say.range.first)
                    val name = AgendaParse.title(headSrc, r.cuts)
                        .replace(Regex("^(?:mande|manda|mandar|envie|envia|enviar|programe|agende|agendar)\\s+(?:uma |a )?(?:mensagem|msg|whatsapp|zap)?\\s*(?:no whatsapp |pelo whatsapp )?", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("^(?:para |pra |pro )", RegexOption.IGNORE_CASE), "").trim()
                    if (name.isEmpty() || textRaw.isEmpty()) return "Para quem e o que devo dizer? Exemplo: mande mensagem para a Maria amanhã às 8 dizendo bom dia."
                    val item = Item(System.currentTimeMillis(), "Mensagem para $name", r.time, "zap", r.repeat, name, textRaw)
                    val list = load(ctx); list.add(item); save(ctx, list); schedule(ctx, item)
                    return "Agendado: na hora ${AgendaParse.fmt(r.time, now)} eu aviso e deixo a mensagem para $name pronta no WhatsApp. Você só toca em enviar." + warn(ctx)
                }
            }
        }

        // lembrete ou compromisso
        val isRemind = REMIND.containsMatchIn(n)
        val isMark = !isRemind && MARK.containsMatchIn(n)
        if ((isRemind || isMark) && !NOT_AGENDA.containsMatchIn(n)) {
            val r = AgendaParse.parse(n, now)
            if (r == null) {
                return if (isRemind) "Quando? Diga, por exemplo: me lembre de pagar a luz amanhã às 9." else null
            }
            var title = AgendaParse.title(src, r.cuts)
            val viaWa = Regex("\\b(no|pelo|por) (whatsapp|zap)\\b").containsMatchIn(n)
            if (viaWa) title = title.replace(Regex("\\s*(?:e )?(?:me )?(?:avis\\w+ )?(?:no|pelo|por) (?:whatsapp|zap)\\b", RegexOption.IGNORE_CASE), "").trim()
            if (title.isEmpty()) title = if (isMark) "Compromisso" else "Lembrete"
            title = title.replaceFirstChar { it.uppercase() }
            val kind = if (isMark) "compromisso" else "lembrete"
            val item = Item(System.currentTimeMillis(), title, r.time, kind, r.repeat, wa = viaWa)
            val list = load(ctx); list.add(item); save(ctx, list); schedule(ctx, item)
            val inCal = kind == "compromisso" && r.repeat.isEmpty() && calendarInsert(ctx, title, r.time)
            val sb = StringBuilder(if (kind == "compromisso") "Marcado: " else "Pronto, vou te lembrar: ")
            sb.append(title).append(", ").append(AgendaParse.fmt(r.time, now))
            when (r.repeat) { "daily" -> sb.append(", todos os dias"); "weekly" -> sb.append(", toda semana") }
            sb.append(".")
            if (!r.hasTime) sb.append(" Como você não disse a hora, deixei para as 9.")
            if (inCal) sb.append(" Também coloquei na agenda do celular.")
            else if (kind == "compromisso" && !calendarGranted(ctx)) sb.append(" Para colocar na agenda do celular, ligue isso em Agenda e lembretes, nos Ajustes.")
            if (viaWa && prefs(ctx).getString("user_phone", "").isNullOrEmpty()) sb.append(" Para o aviso no WhatsApp, diga: meu número é, e o seu número.")
            sb.append(warn(ctx))
            return sb.toString()
        }
        return null
    }

    private fun warn(ctx: Context): String {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            return " Atenção: as notificações da Nova estão bloqueadas. Libere nos Ajustes do celular para eu conseguir te avisar."
        return ""
    }
}
