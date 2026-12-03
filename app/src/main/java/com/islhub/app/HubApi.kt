package com.islhub.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal object HubApi {
    private const val BASE = "https://whbohsawactdtjtxfsdm.supabase.co/functions/v1/isl-hub"
    private const val GITHUB_LATEST_RELEASE = "https://api.github.com/repos/isaacsilvabsb-a11y/ISL-Hub-Android/releases/latest"

    data class HubApp(val id: String, val name: String)
    data class Activation(val token: String, val apps: List<HubApp>)
    data class Selection(val name: String, val downloadUrl: String)
    data class UpdateInfo(val latestVersion: String, val message: String, val downloadUrl: String?, val force: Boolean)

    private fun post(path: String, payload: JSONObject): JSONObject {
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val result = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) throw IllegalStateException(result.optString("error").ifBlank { "Falha de comunicação ($code)." })
            return result
        } finally {
            connection.disconnect()
        }
    }

    private fun getUrl(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val result = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) throw IllegalStateException("Falha ao consultar atualização ($code).")
            return result
        } finally {
            connection.disconnect()
        }
    }

    private fun get(path: String): JSONObject = getUrl(BASE + path)

    fun checkForUpdate(currentVersion: String): UpdateInfo? {
        val encodedVersion = URLEncoder.encode(currentVersion, "UTF-8")
        return try {
            val result = get("/api/version?platform=android&version=$encodedVersion")
            val latest = result.optString("latest_version").trim()
            if (latest.isBlank() || compareVersions(latest, currentVersion) <= 0) null else UpdateInfo(
                latestVersion = latest,
                message = result.optString("message").trim(),
                downloadUrl = result.optString("download_url").trim().ifBlank { null },
                force = result.optBoolean("force_update", false)
            )
        } catch (_: Exception) {
            val release = getUrl(GITHUB_LATEST_RELEASE)
            val tag = release.optString("tag_name").removePrefix("v").trim()
            if (tag.isBlank() || compareVersions(tag, currentVersion) <= 0) return null
            val assets = release.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url").trim().ifBlank { null }
                    break
                }
            }
            UpdateInfo(tag, release.optString("body").trim(), apkUrl, false)
        }
    }

    private fun compareVersions(left: String, right: String): Int {
        val a = left.split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
        val b = right.split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(a.size, b.size)) {
            val comparison = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (comparison != 0) return comparison
        }
        return 0
    }

    fun activate(code: String, installId: String, name: String, model: String, osVersion: String): Activation {
        val device = JSONObject().put("install_id", installId).put("name", name).put("model", model)
            .put("os", "Android").put("os_version", osVersion)
        val result = post("/api/activate", JSONObject().put("code", code).put("device", device))
        val appsJson = result.optJSONArray("apps") ?: throw IllegalStateException("O servidor não retornou os aplicativos.")
        val apps = (0 until appsJson.length()).mapNotNull { index ->
            val item = appsJson.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").trim()
            val nameValue = item.optString("name").trim()
            if (id.isBlank() || nameValue.isBlank() || isRemovedApp(id, nameValue)) null else HubApp(id, nameValue)
        }
        if (apps.isEmpty()) throw IllegalStateException("Nenhum aplicativo está disponível no momento.")
        return Activation(result.getString("activation_token"), apps)
    }

    fun selectApp(token: String, appId: String): Selection {
        val result = post("/api/select-app", JSONObject().put("activation_token", token).put("app_id", appId))
        val url = result.optString("download_url")
        if (!url.startsWith("https://")) throw IllegalStateException("O servidor retornou um link de download inválido.")
        return Selection(result.optString("app_name", "Aplicativo"), url)
    }

    private fun isRemovedApp(id: String, name: String): Boolean {
        val normalizedId = id.lowercase().filter { it.isLetterOrDigit() }
        val normalizedName = name.lowercase().filter { it.isLetterOrDigit() }
        return normalizedId == "newone" || normalizedName == "newone"
    }
}
