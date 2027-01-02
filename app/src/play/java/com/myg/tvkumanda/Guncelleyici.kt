package com.myg.tvkumanda

import android.app.Activity
import android.content.Context

/** Play paketi kendini güncellemez (mağaza kuralı): güncellemeyi Play yapar. */
object Guncelleyici {
    fun kurulu(c: Context) = c.packageManager.getPackageInfo(c.packageName, 0).longVersionCode.toInt()

    @Suppress("UNUSED_PARAMETER")
    fun denetle(a: Activity, elle: Boolean = false) = Unit
}
