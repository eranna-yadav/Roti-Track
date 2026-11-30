package com.rotitrack.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.rotitrack.app.MainActivity
import com.rotitrack.app.R
import com.rotitrack.app.domain.Days
import com.rotitrack.app.i18n.t
import com.rotitrack.app.rotiTrack
import java.util.Locale

/**
 * The home screen widget: today's water, calories and steps (or streak), with a button that logs
 * the usual glass of water without opening the app. It is redrawn after every change the app saves
 * (see AppStore.onChange) and every half hour, so a new day shows up on its own.
 */
class TodayWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ADD_WATER) {
            val store = context.rotiTrack.activeStore
            if (store == null || !store.profile.onboarded) {
                context.startActivity(openApp(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                store.addWater(store.profile.cupMl) // Saving redraws the widget.
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_ADD_WATER = "com.rotitrack.app.widget.ADD_WATER"

        /** Redraws every placed widget. Cheap when there are none. */
        fun refresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context))
            }
        }

        private fun openApp(context: Context) =
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        private fun n(v: Int) = "%,d".format(Locale.ENGLISH, v)

        private fun percent(v: Int, goal: Int) = if (goal <= 0) 0 else (v * 100 / goal).coerceIn(0, 100)

        private fun views(context: Context): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_today)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0, openApp(context), flags))
            v.setOnClickPendingIntent(
                R.id.widget_add_water,
                PendingIntent.getBroadcast(context, 1, Intent(context, TodayWidget::class.java).setAction(ACTION_ADD_WATER), flags),
            )
            v.setTextViewText(R.id.widget_title, t("Roti Track · Today"))

            val store = context.rotiTrack.activeStore
            if (store == null || !store.profile.onboarded) {
                v.setTextViewText(R.id.widget_add_water, t("Open"))
                v.setTextViewText(R.id.widget_water, t("💧 Track your water"))
                v.setTextViewText(R.id.widget_kcal, t("🍛 Count your calories"))
                v.setTextViewText(R.id.widget_extra, t("Open Roti Track to get started"))
                v.setProgressBar(R.id.widget_water_bar, 100, 0, false)
                v.setProgressBar(R.id.widget_kcal_bar, 100, 0, false)
                return v
            }

            val day = Days.today()
            val p = store.profile
            val water = store.waterTotal(day)
            val kcal = store.totals(day).kcal
            val kcalGoal = store.calorieGoalFor(day)
            v.setTextViewText(R.id.widget_add_water, "+ ${p.cupMl} ml")
            v.setTextViewText(R.id.widget_water, "💧 " + t("{0} / {1} ml", n(water), n(p.waterGoalMl)))
            v.setProgressBar(R.id.widget_water_bar, 100, percent(water, p.waterGoalMl), false)
            v.setTextViewText(R.id.widget_kcal, "🍛 " + t("{0} / {1} kcal", n(kcal), n(kcalGoal)))
            v.setProgressBar(R.id.widget_kcal_bar, 100, percent(kcal, kcalGoal), false)
            v.setTextViewText(
                R.id.widget_extra,
                if (store.prefs.stepsOn) "👟 " + t("{0} / {1} steps", n(store.stepsFor(day)), n(store.prefs.stepGoal))
                else "🔥 " + t("{0}-day streak", store.streak()),
            )
            return v
        }
    }
}
