package com.example.cyclingterminal

import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.zip.GZIPInputStream
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLException
import kotlin.math.roundToInt

internal class WeatherServiceException(val displayMessage: String) : IOException(displayMessage)

internal data class WeatherSnapshot(
    val weather: WindData,
    val alerts: List<WeatherAlert>,
    val alertMessage: String = "",
)

/** 和风天气适配器。凭据不放在 URL 中，也不跟随重定向转发给其他域名。 */
internal class QWeatherClient(
    private val openConnection: (URL) -> HttpsURLConnection = {
        it.openConnection() as HttpsURLConnection
    },
) {
    fun fetch(
        host: String,
        key: String,
        cityName: String,
        latitude: Double,
        longitude: Double,
        includeAlerts: Boolean = true,
    ): WeatherSnapshot {
        WeatherConfiguration.validationError(host, key)?.let { throw WeatherServiceException(it) }
        val safeHost = WeatherConfiguration.normalizeHost(host)!!
        val place = resolveCity(safeHost, key.trim(), cityName.trim(), latitude, longitude)
        val position = "${coordinate(place.latitude)}/${coordinate(place.longitude)}"
        val weather = parseWeather(
            requestJson(safeHost, key.trim(), "/weather/v1/current/$position?lang=zh"),
            place.name,
        )
        if (!includeAlerts) return WeatherSnapshot(weather, emptyList())
        return try {
            val alerts = parseAlerts(
                requestJson(safeHost, key.trim(), "/weatheralert/v1/current/$position?lang=zh"),
            )
            WeatherSnapshot(weather, alerts)
        } catch (failure: Exception) {
            WeatherSnapshot(weather, emptyList(), "预警暂不可用：${errorMessage(failure)}")
        }
    }

    private data class Place(val latitude: Double, val longitude: Double, val name: String)

    private fun resolveCity(
        host: String,
        key: String,
        cityName: String,
        latitude: Double,
        longitude: Double,
    ): Place {
        val manual = cityName.isNotEmpty()
        if (!manual && (!latitude.isFinite() || !longitude.isFinite())) {
            throw WeatherServiceException("正在等待定位，也可以在设置中填写天气城市")
        }
        val query = if (manual) cityName else {
            String.format(Locale.ROOT, "%.2f,%.2f", longitude, latitude)
        }
        val root = try {
            requestJson(
                host,
                key,
                "/geo/v2/city/lookup?location=${URLEncoder.encode(query, "UTF-8")}&number=1&lang=zh",
            )
        } catch (failure: Exception) {
            // 实况接口接受经纬度；反查城市失败不应使已定位设备完全失去天气。
            if (!manual) return Place(latitude, longitude, "附近天气")
            throw failure
        }
        val place = root.optJSONArray("location")?.optJSONObject(0)
        if (place == null) {
            if (!manual) return Place(latitude, longitude, "附近天气")
            throw WeatherServiceException("未找到这个城市，请填写更完整的市、区名称")
        }
        val resolvedLat = place.optDouble("lat", Double.NaN)
        val resolvedLon = place.optDouble("lon", Double.NaN)
        if (!resolvedLat.isFinite() || !resolvedLon.isFinite()) {
            throw WeatherServiceException("城市接口未返回有效坐标，请检查 API Host")
        }
        val resolvedName = if (manual) place.optString("name", cityName) else {
            place.optString("adm2").ifBlank {
                place.optString("adm1").ifBlank { place.optString("name", "附近天气") }
            }
        }
        // 自动定位保留精确坐标，不将骑行中的位置替换成整个城市的中心点。
        return if (manual) Place(resolvedLat, resolvedLon, resolvedName)
        else Place(latitude, longitude, resolvedName)
    }

    private fun requestJson(host: String, key: String, path: String): JSONObject {
        val connection = openConnection(URL("https://$host$path"))
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("X-QW-Api-Key", key)
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Accept-Encoding", "gzip")
            connection.setRequestProperty("User-Agent", "CyclingTerminal/2.0 Android")
            val status = connection.responseCode
            if (status !in 200..299) throw WeatherServiceException(httpError(status))
            val stream = connection.inputStream
            val decoded = if (connection.contentEncoding.equals("gzip", ignoreCase = true)) {
                GZIPInputStream(stream)
            } else stream
            val text = decoded.bufferedReader(Charsets.UTF_8).use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (result.length + count > MAX_RESPONSE_CHARACTERS) {
                        throw WeatherServiceException("天气接口返回的数据过大，请检查 API Host")
                    }
                    result.append(buffer, 0, count)
                }
                result.toString()
            }
            val json = JSONObject(text)
            val apiCode = json.optString("code", "")
            if (apiCode.isNotEmpty() && apiCode != "200") {
                throw WeatherServiceException(
                    if (apiCode == "204" || apiCode == "404") "未找到这个城市或天气数据"
                    else httpError(apiCode.toIntOrNull() ?: 500),
                )
            }
            json
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseWeather(root: JSONObject, cityName: String): WindData {
        if (!root.has("temperature") || (!root.has("condition") && !root.has("wind"))) {
            throw WeatherServiceException("接口返回格式不匹配，请使用和风天气 API Host")
        }
        val condition = root.optJSONObject("condition")?.optString("text", "").orEmpty()
        val temperature = root.optJSONObject("temperature")?.optDouble("value", Double.NaN)
            ?.toFloat() ?: Float.NaN
        val humidity = root.optDouble("humidity", Double.NaN)
        val wind = root.optJSONObject("wind")
        val direction = wind?.optJSONObject("direction")?.optDouble("degree", Double.NaN)
            ?.toFloat() ?: Float.NaN
        val windSpeed = wind?.optJSONObject("speed")?.optDouble("value", Double.NaN)
            ?.toFloat() ?: Float.NaN
        val windScale = wind?.optInt("scale", -1) ?: -1
        val precipitation = root.optJSONObject("precipitation")
        if (!temperature.isFinite() && condition.isBlank() && !windSpeed.isFinite()) {
            throw WeatherServiceException("天气接口没有返回有效实况数据")
        }
        return WindData(
            speedKmh = if (windSpeed.isFinite()) windSpeed * 3.6f else Float.NaN,
            directionDeg = direction,
            directionText = if (direction.isFinite()) degreeToCompassText(direction) else "",
            windLevel = if (windScale >= 0) "${windScale}级" else "",
            tempC = temperature,
            humidity = if (humidity.isFinite()) "${(humidity * 100).roundToInt()}%" else "",
            cityName = cityName,
            condition = condition,
            precipType = precipitation?.optString("type", "").orEmpty(),
            precipAmount = precipitation?.optJSONObject("amount")?.optDouble("value", Double.NaN)
                ?.toFloat() ?: Float.NaN,
        )
    }

    internal fun parseAlerts(root: JSONObject): List<WeatherAlert> {
        val alerts = root.optJSONArray("alerts") ?: run {
            if (root.optJSONObject("metadata")?.optBoolean("zeroResult", false) == true) {
                return emptyList()
            }
            throw WeatherServiceException("预警接口返回格式不匹配，请检查 API Host")
        }
        return buildList {
            for (index in 0 until alerts.length()) {
                val value = alerts.optJSONObject(index) ?: continue
                val headline = value.optString("headline", "")
                val description = value.optString("description", "")
                add(
                    WeatherAlert(
                        id = value.optString("id", "").ifBlank {
                            "${headline.hashCode()}:${description.hashCode()}"
                        },
                        headline = headline,
                        eventType = value.optJSONObject("eventType")?.optString("name", "").orEmpty(),
                        severityLabel = severityLabel(
                            value.optJSONObject("color")?.optString("code", "").orEmpty(),
                            value.optString("severity", ""),
                        ),
                        description = description,
                        instruction = value.optString("instruction", ""),
                        senderName = value.optString("senderName", ""),
                    ),
                )
            }
        }
    }

    private fun coordinate(value: Double): String = String.format(Locale.ROOT, "%.4f", value)

    private fun degreeToCompassText(degrees: Float): String {
        val direction = ((degrees % 360f) + 360f) % 360f
        val index = ((direction + 22.5f) / 45f).toInt() % 8
        return arrayOf("北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风")[index]
    }

    private fun severityLabel(colorCode: String, severity: String): String {
        val level = when (colorCode.lowercase(Locale.ROOT)) {
            "blue" -> "蓝色"
            "yellow", "amber" -> "黄色"
            "orange" -> "橙色"
            "red" -> "红色"
            else -> when (severity.lowercase(Locale.ROOT)) {
                "minor" -> "蓝色"
                "moderate" -> "黄色"
                "severe" -> "橙色"
                "extreme" -> "红色"
                else -> ""
            }
        }
        return if (level.isEmpty()) "" else "${level}预警"
    }

    private fun httpError(code: Int): String = when (code) {
        in 300..399 -> "API Host 返回了重定向，请填写最终的 HTTPS 域名"
        400 -> "天气请求参数无效，请检查城市和 API Host"
        401 -> "认证失败，请检查 API Key 与 API Host 是否配套"
        402, 403 -> "请求被拒绝，请检查 Host、账户额度与接口访问权限"
        404 -> "接口不存在，请确认填写的是和风天气专属 API Host"
        429 -> "请求次数过多，请稍后重试或检查账户额度"
        in 500..599 -> "天气服务暂时不可用，请稍后重试"
        else -> "天气请求失败（状态码 $code）"
    }

    companion object {
        private const val MAX_RESPONSE_CHARACTERS = 1_048_576

        fun errorMessage(failure: Exception): String = when (failure) {
            is WeatherServiceException -> failure.displayMessage
            is UnknownHostException -> "无法连接 API Host，请检查域名和网络"
            is SocketTimeoutException -> "天气连接超时，请检查网络后重试"
            is SSLException -> "HTTPS 证书验证失败，请检查 API Host 与设备时间"
            is JSONException -> "接口返回格式不匹配，请检查 API Host"
            else -> "天气获取失败，请检查网络和 API 配置后重试"
        }
    }
}
