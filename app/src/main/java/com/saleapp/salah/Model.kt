package com.saleapp.salah

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.TimeZone

/** App settings and prayed-state, saved in SharedPreferences. Also usable from receivers. */
class Model(private val ctx: Context) {
    private val sp = ctx.getSharedPreferences("salah", Context.MODE_PRIVATE)
    val tz: TimeZone = TimeZone.getDefault()

    var place by mutableStateOf(
        Place(
            sp.getString("lat", null)?.toDoubleOrNull() ?: 21.3891,
            sp.getString("lng", null)?.toDoubleOrNull() ?: 39.8579,
            sp.getString("pname", null) ?: "مكة المكرمة",
        )
    )
        private set
    var method by mutableStateOf(M.values().firstOrNull { it.key == sp.getString("method", "uq") } ?: M.UQ)
        private set
    var offsets by mutableStateOf(P.values().associate { it.key to sp.getInt("off_" + it.key, 0) })
        private set
    private var doneVer by mutableIntStateOf(0)

    val done: Set<String>
        get() { doneVer; return sp.getStringSet("done", emptySet())?.toSet() ?: emptySet() }

    fun isDone(id: String) = id in done

    fun updatePlace(p: Place) {
        place = p
        sp.edit().putString("lat", p.lat.toString()).putString("lng", p.lng.toString()).putString("pname", p.name).apply()
        Scheduler.scheduleAll(ctx)
    }

    fun updateMethod(m: M) {
        method = m; sp.edit().putString("method", m.key).apply(); Scheduler.scheduleAll(ctx)
    }

    fun setOffset(p: P, v: Int) {
        val n = v.coerceIn(-30, 30)
        offsets = offsets + (p.key to n)
        sp.edit().putInt("off_" + p.key, n).apply(); Scheduler.scheduleAll(ctx)
    }

    fun markDone(id: String) {
        val s = (sp.getStringSet("done", emptySet()) ?: emptySet()).toMutableSet(); s.add(id)
        sp.edit().putStringSet("done", s).apply(); doneVer++
        Scheduler.cancelFollowUps(ctx, id)
    }

    fun unmarkDone(id: String) {
        val s = (sp.getStringSet("done", emptySet()) ?: emptySet()).toMutableSet(); s.remove(id)
        sp.edit().putStringSet("done", s).apply(); doneVer++
        Scheduler.scheduleAll(ctx)
    }

    fun reload() { doneVer++ }

    fun events(dayOffset: Int, now: Long) = Pt.events(dayOffset, now, place, method, offsets, tz)

    fun state(now: Long): St {
        val all = events(-1, now) + events(0, now) + events(1, now)
        val i = maxOf(1, all.indexOfFirst { it.at > now }.let { if (it < 0) 1 else it })
        val last = all[i - 1]
        val next = all.drop(i).first { it.p.isPrayer }
        return St(last, if (last.p.isPrayer) last else null, next, events(0, now))
    }
}
