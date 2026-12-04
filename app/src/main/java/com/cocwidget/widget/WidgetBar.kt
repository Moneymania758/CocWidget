package com.cocwidget.widget

import com.cocwidget.R

// How thick a Sections or Pages widget's progress bars are. Thin is a line under each name. Thick
// fills the row behind its text, as rows looked before 3.0, which some players asked to have back.
// Timeline's rows already fill behind their text, so it has no choice.
enum class WidgetBar(val key: String, val label: Int, val hint: Int) {
    THIN("thin", R.string.widget_bar_thin, R.string.widget_bar_thin_hint),
    THICK("thick", R.string.widget_bar_thick, R.string.widget_bar_thick_hint);

    companion object {
        fun of(key: String?): WidgetBar? = entries.firstOrNull { it.key == key }
    }
}
