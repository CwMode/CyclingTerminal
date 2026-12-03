package com.example.cyclingterminal

import java.net.URI
import java.util.Locale

enum class WeatherStatus {
    UNCONFIGURED, DISABLED, WAITING_FOR_LOCATION, UPDATING, READY, ERROR,
}

data class WeatherConnectionState(
    val status: WeatherStatus = WeatherStatus.UNCONFIGURED,
    val message: String = "请在设置中填写天气 API Host 和 API Key",
    /** 最后一次成功取得天气数据的时间；失败后保留，便于识别旧数据。 */
    val updatedAtMillis: Long = 0L,
    /** 实况天气成功而预警服务失败时，单独说明，不冒充“没有预警”。 */
    val alertMessage: String = "",
)

/** Host 只接收域名或 https://域名，API 路径由应用按和风天气协议拼接。 */
object WeatherConfiguration {
    fun normalizeHost(input: String): String? {
        val value = input.trim()
        if (value.isEmpty()) return ""
        if (value.any { it.isWhitespace() || it.code < 32 }) return null
        val uri = try {
            URI(if ("://" in value) value else "https://$value")
        } catch (_: Exception) {
            return null
        }
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null ||
            uri.port !in listOf(-1, 443) ||
            (!uri.path.isNullOrEmpty() && uri.path != "/")
        ) return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host.length > 253 || host.endsWith('.') || !host.contains('.')) return null
        if (host.split('.').any { label ->
                label.isEmpty() || label.length > 63 || label.startsWith('-') ||
                    label.endsWith('-') || label.any { !it.isLetterOrDigit() && it != '-' }
            }
        ) return null
        return host
    }

    fun validationError(host: String, key: String, allowEmpty: Boolean = false): String? {
        if (allowEmpty && host.isBlank() && key.isBlank()) return null
        if (host.isBlank()) return "请填写 API Host，可在和风天气控制台的设置中查看"
        if (normalizeHost(host) == null) return "Host 请填写域名或 HTTPS 域名，不要包含接口路径、参数或账号"
        if (key.isBlank()) return "请填写 API Key"
        val trimmedKey = key.trim()
        if (trimmedKey.length > 2048 || trimmedKey.any { it.code !in 33..126 }) {
            return "API Key 中不能包含空格、换行或中文，请重新复制"
        }
        return null
    }
}
