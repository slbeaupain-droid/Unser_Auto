package de.unserauto.app.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Errors the UI can explain in plain words. Messages never contain the token. */
sealed class HaError : Exception() {
    /** Token wrong, expired or deleted in Home Assistant. */
    data object Unauthorized : HaError()

    /** Home Assistant could not be reached (not at home and WireGuard off, server down, wrong address). */
    data object Unreachable : HaError()

    /** Plain HTTP to an address other than the allowed home server. */
    data object CleartextBlocked : HaError()

    /** Home Assistant answered, but not as expected. */
    data class BadResponse(val code: Int) : HaError()

    /** No car from the Stellantis Vehicles integration was found. */
    data object NoVehicle : HaError()
}

/** One entity as returned by GET /api/states. */
data class HaState(
    val entityId: String,
    val state: String,
    val lastChanged: String,
    val attributes: JSONObject,
)

/**
 * Minimal Home Assistant REST client (no third-party HTTP library).
 * Only talks to the single base URL the user configured.
 */
class HaClient(baseUrl: String, private val token: String) {

    private val base: String = normalizeBaseUrl(baseUrl)

    /** Reads all states. Throws [HaError]. */
    suspend fun states(): Map<String, HaState> = withContext(Dispatchers.IO) {
        val body = request("GET", "/api/states", null)
        try {
            val array = JSONArray(body)
            buildMap {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val id = o.getString("entity_id")
                    put(
                        id,
                        HaState(
                            entityId = id,
                            state = o.optString("state"),
                            lastChanged = o.optString("last_changed"),
                            attributes = o.optJSONObject("attributes") ?: JSONObject(),
                        ),
                    )
                }
            }
        } catch (e: JSONException) {
            throw HaError.BadResponse(200)
        }
    }

    /** Calls a service, e.g. button.press for one entity. Throws [HaError]. */
    suspend fun callService(domain: String, service: String, entityId: String, data: Map<String, Any> = emptyMap()) {
        require(SAFE_NAME.matches(domain) && SAFE_NAME.matches(service)) { "invalid service" }
        val payload = JSONObject().put("entity_id", entityId)
        data.forEach { (k, v) -> payload.put(k, v) }
        withContext(Dispatchers.IO) { request("POST", "/api/services/$domain/$service", payload.toString()) }
    }

    private fun request(method: String, path: String, jsonBody: String?): String {
        val connection = try {
            (URL(base + path).openConnection() as HttpURLConnection)
        } catch (e: IOException) {
            throw HaError.Unreachable
        }
        try {
            connection.requestMethod = method
            connection.connectTimeout = 8_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            when {
                code == 401 || code == 403 -> throw HaError.Unauthorized
                code !in 200..299 -> throw HaError.BadResponse(code)
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val text = reader.readText()
                if (text.length > MAX_BODY_CHARS) throw HaError.BadResponse(code)
                text
            }
        } catch (e: HaError) {
            throw e
        } catch (e: IOException) {
            if (e.message?.contains("CLEARTEXT", ignoreCase = true) == true) throw HaError.CleartextBlocked
            throw HaError.Unreachable
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private val SAFE_NAME = Regex("^[a-z_]+$")
        private const val MAX_BODY_CHARS = 8_000_000

        /**
         * Accepts "http(s)://host[:port]" with an optional trailing slash and nothing else.
         * Returns null when the input is not such an address.
         */
        fun parseBaseUrl(input: String): String? = runCatching { normalizeBaseUrl(input) }.getOrNull()

        private fun normalizeBaseUrl(input: String): String {
            val trimmed = input.trim().trimEnd('/')
            val uri = URI(trimmed)
            require(uri.scheme == "http" || uri.scheme == "https")
            require(!uri.host.isNullOrBlank())
            require(uri.rawPath.isNullOrEmpty() && uri.rawQuery == null && uri.rawFragment == null && uri.rawUserInfo == null)
            return trimmed
        }
    }
}
