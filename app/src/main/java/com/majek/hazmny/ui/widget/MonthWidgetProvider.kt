package com.majek.hazmny.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * The launcher's entry point for the widget: every update asks [MonthWidget] to read the
 * month again and paint all the widgets, so two copies on two home screens agree.
 */
class MonthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MonthWidget.refresh(context)
    }
}
