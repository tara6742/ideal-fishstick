package com.nova.assistente

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Recebe a hora dos lembretes, os botões da notificação (Feito, Adiar) e a volta do celular depois de reiniciar. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getLongExtra("id", -1L)
        try {
            when (intent.action) {
                NovaAgenda.ACT_FIRE -> NovaAgenda.fire(ctx, id)
                NovaAgenda.ACT_DONE -> NovaAgenda.markDone(ctx, id)
                NovaAgenda.ACT_SNOOZE -> NovaAgenda.snooze(ctx, id, 10)
                NovaAgenda.ACT_SUMMARY -> NovaAgenda.fireSummary(ctx)
                NovaAgenda.ACT_SYNC -> { NovaAgenda.syncCalendar(ctx); NovaAgenda.scheduleSync(ctx) }
                Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> NovaAgenda.rescheduleAll(ctx)
            }
        } catch (e: Exception) {
            // não deixa o app cair por causa de um lembrete
        }
    }
}
