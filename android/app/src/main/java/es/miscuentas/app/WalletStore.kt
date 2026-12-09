package es.miscuentas.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Cola de pagos leídos de las notificaciones hasta que la app los recoge. */
object WalletStore {
    @Volatile var onNew: (() -> Unit)? = null

    private const val PREFS = "wallet"
    private const val DEDUP_MS = 15 * 60 * 1000L

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun add(c: Context, sig: String, amountCents: Long, merchant: String, ts: Long) {
        val p = prefs(c)
        val seen = JSONObject(p.getString("seen", "{}")!!)
        val last = seen.optLong(sig, 0L)
        if (last != 0L && ts - last < DEDUP_MS) return
        seen.put(sig, ts)
        // limpiar firmas de hace más de 2 días
        val old = mutableListOf<String>()
        seen.keys().forEach { k -> if (ts - seen.optLong(k) > 2 * 86_400_000L) old.add(k) }
        old.forEach { seen.remove(it) }

        val q = JSONArray(p.getString("queue", "[]"))
        q.put(
            JSONObject()
                .put("id", sig.hashCode().toUInt().toString(36) + ts.toString(36))
                .put("amt", amountCents)
                .put("merchant", merchant)
                .put("ts", ts)
        )
        p.edit().putString("seen", seen.toString()).putString("queue", q.toString()).apply()
        onNew?.invoke()
    }

    @Synchronized
    fun take(c: Context): String {
        val p = prefs(c)
        val q = p.getString("queue", "[]")!!
        p.edit().putString("queue", "[]").apply()
        return q
    }

    @Synchronized
    fun log(c: Context, title: String, text: String, parsed: String) {
        val p = prefs(c)
        val a = JSONArray(p.getString("raw", "[]"))
        a.put(
            JSONObject()
                .put("ts", System.currentTimeMillis())
                .put("title", title)
                .put("text", text)
                .put("parsed", parsed)
        )
        while (a.length() > 15) a.remove(0)
        p.edit().putString("raw", a.toString()).apply()
    }

    fun recent(c: Context): String = prefs(c).getString("raw", "[]")!!
}
