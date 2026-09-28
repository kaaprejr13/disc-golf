package com.discgolf.ljubljana.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Thin HTTP transport for group sync. Pure I/O over [HttpURLConnection] + Gson — no game
 * logic, no merging (that's [Merge]). Every call returns null on any failure so callers can
 * stay best-effort: a dead course connection just means "no sync right now".
 *
 * Wire protocol (see server/sync.py): the canonical state is `{version, blob}` where blob is
 * a BackupData object. We carry the blob as a raw JSON string so we never have to round-trip
 * it through a typed model here.
 */
object SyncClient {
    private val gson = Gson()
    private const val CONNECT_TIMEOUT = 10_000
    private const val READ_TIMEOUT = 20_000

    /** Current server state. [blobJson] is the serialized BackupData object, or null if the group is empty. */
    data class Pulled(val version: Long, val blobJson: String?)

    /** Result of a compare-and-set write. [ok]=false means the base version was stale; [blobJson] is then the current server blob. */
    data class Pushed(val ok: Boolean, val version: Long, val blobJson: String?)

    fun pull(baseUrl: String, group: String, token: String): Pulled? {
        return try {
            val conn = open(baseUrl, "GET", group, token)
            try {
                if (conn.responseCode != 200) return null
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val obj = gson.fromJson(text, JsonObject::class.java) ?: return null
                Pulled(obj.get("version")?.asLong ?: 0L, blobOf(obj))
            } finally { conn.disconnect() }
        } catch (e: Exception) { null }
    }

    fun push(baseUrl: String, group: String, token: String, baseVersion: Long, blobJson: String): Pushed? {
        return try {
            val conn = open(baseUrl, "POST", group, token)
            try {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                val body = "{\"baseVersion\":$baseVersion,\"blob\":$blobJson}"
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                // Both 200 (ok) and 409 (stale) carry {ok, version, blob}; other codes are failures.
                if (code != 200 && code != 409) return null
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: return null
                val obj = gson.fromJson(text, JsonObject::class.java) ?: return null
                // Demand both fields rather than inferring "written" from the status code: a
                // proxy or captive portal can answer 200 with something that isn't our server,
                // and treating that as an accepted write would drop the round it "confirmed".
                val ok = obj.get("ok")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: return null
                val version = obj.get("version")?.takeIf { it.isJsonPrimitive }?.asLong ?: return null
                Pushed(ok, version, blobOf(obj))
            } finally { conn.disconnect() }
        } catch (e: Exception) { null }
    }

    private fun blobOf(obj: JsonObject): String? {
        val blob = obj.get("blob")
        return if (blob == null || blob.isJsonNull) null else gson.toJson(blob)
    }

    private fun open(baseUrl: String, method: String, group: String, token: String): HttpURLConnection {
        val conn = URL(baseUrl.trimEnd('/') + "/sync").openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = CONNECT_TIMEOUT
        conn.readTimeout = READ_TIMEOUT
        // Never chase a redirect: a captive portal answering 302 would otherwise receive the
        // group's whole blob — bearer token included — at whatever address it names.
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("X-Group", group)
        conn.setRequestProperty("Accept", "application/json")
        return conn
    }
}

/**
 * One pasteable "group code" that packs the server URL, group id and token, so a friend
 * sets everything up with a single paste. Not encryption — just a tidy envelope (the real
 * privacy boundary is Tailscale + the bearer token).
 */
object SyncCode {
    fun encode(url: String, group: String, token: String): String =
        java.util.Base64.getEncoder()
            .encodeToString("${url.trim()}\n${group.trim()}\n${token.trim()}".toByteArray(Charsets.UTF_8))

    /** Decode to (url, group, token), or null if the code is malformed. */
    fun decode(code: String): Triple<String, String, String>? = try {
        // The MIME decoder tolerates line breaks, like android.util.Base64.DEFAULT did.
        val parts = String(java.util.Base64.getMimeDecoder().decode(code.trim()), Charsets.UTF_8).split("\n")
        if (parts.size == 3 && parts.all { it.isNotBlank() }) Triple(parts[0].trim(), parts[1].trim(), parts[2].trim()) else null
    } catch (e: Exception) { null }
}

/**
 * Which server addresses the app will send the group token to. HTTPS anywhere; plain HTTP only
 * inside the tailnet (WireGuard already encrypts that hop) or on this device. A LAN IP or a
 * router port-forward over plain HTTP would expose the token, so those are refused.
 * (Android's network-security config can't express Tailscale's 100.64.0.0/10 range, hence a
 * check here rather than there.)
 */
object SyncUrls {
    fun isAllowed(url: String): Boolean {
        val u = try { java.net.URI(url.trim()) } catch (e: Exception) { return false }
        val host = (u.host ?: return false).lowercase().trim('[', ']')
        return when (u.scheme?.lowercase()) {
            "https" -> true
            "http" -> host.endsWith(".ts.net") || host == "localhost" || host == "127.0.0.1" ||
                isTailscaleIpv4(host) || host.startsWith("fd7a:115c:a1e0:")
            else -> false
        }
    }

    /** 100.64.0.0/10 — the CGNAT range Tailscale hands out. */
    private fun isTailscaleIpv4(host: String): Boolean {
        val p = host.split(".").mapNotNull { it.toIntOrNull() }
        return p.size == 4 && p.all { it in 0..255 } && p[0] == 100 && p[1] in 64..127
    }
}
