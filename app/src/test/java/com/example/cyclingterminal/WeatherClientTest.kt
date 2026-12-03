package com.example.cyclingterminal

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.net.URLDecoder
import java.security.cert.Certificate
import java.util.ArrayDeque
import java.util.zip.GZIPOutputStream
import javax.net.ssl.HttpsURLConnection

/**
 * JSON fixtures follow QWeather's documented current-weather / GeoAPI / alert schemas.
 * https://dev.qweather.com/en/docs/api/weather/weather-current/
 * All connections are local fakes: these tests never contact a weather service or need real keys.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeatherClientTest {
    @Test
    fun hostNormalizationAcceptsCopiedHttpsDomainAndRejectsUnsafeOrAmbiguousInputs() {
        assertEquals(HOST, WeatherConfiguration.normalizeHost("  HTTPS://Example.Qweatherapi.com:443/  "))
        assertEquals(HOST, WeatherConfiguration.normalizeHost(HOST))
        val invalidHosts = listOf(
            "http://$HOST",
            "https://$HOST/weather/v1/current",
            "https://$HOST?key=secret",
            "https://$HOST#fragment",
            "https://person:password@$HOST",
            "https://$HOST:8443",
            "https://bad host.example",
            "https://bad..example",
        )
        invalidHosts.forEach { assertNull(it, WeatherConfiguration.normalizeHost(it)) }
        assertNotNull(WeatherConfiguration.validationError(HOST, "key\r\nX-Other: injected"))
        assertNotNull(WeatherConfiguration.validationError(HOST, "key with spaces"))
    }

    @Test
    fun emptyCredentialsCanBeClearedButCannotStartANetworkRequest() {
        assertNull(WeatherConfiguration.validationError("", "", allowEmpty = true))
        assertNotNull(WeatherConfiguration.validationError(HOST, "", allowEmpty = true))
        assertNotNull(WeatherConfiguration.validationError("", TEST_KEY, allowEmpty = true))
        var connectionCount = 0
        val client = QWeatherClient {
            connectionCount++
            throw AssertionError("Empty credentials must be rejected before a connection is opened")
        }
        listOf("" to "", HOST to "", "" to TEST_KEY).forEach { (host, key) ->
            assertThrows(WeatherServiceException::class.java) {
                client.fetch(host, key, "北京", Double.NaN, Double.NaN)
            }
        }
        assertEquals(0, connectionCount)
    }

    @Test
    fun officialWeatherUnitsBecomeKilometersPerHourAndPercentageWithoutLosingRain() {
        val weather = QWeatherClient().parseWeather(JSONObject(WEATHER_JSON), "北京")
        assertEquals(18f, weather.speedKmh, 0.0001f)
        assertEquals("69%", weather.humidity)
        assertEquals(26.5f, weather.tempC, 0.0001f)
        assertEquals(225f, weather.directionDeg, 0.0001f)
        assertEquals("西南风", weather.directionText)
        assertEquals("3级", weather.windLevel)
        assertEquals("小雨", weather.condition)
        assertEquals("rain", weather.precipType)
        assertEquals(2.5f, weather.precipAmount, 0.0001f)
        assertEquals("北京", weather.cityName)
    }

    @Test
    fun unavailableMeasurementsRemainUnknownAndMalformedPayloadsDoNotLookSuccessful() {
        val client = QWeatherClient()
        val partial = client.parseWeather(
            JSONObject("""{"temperature":{"value":20},"condition":{"text":"晴"}}"""),
            "南京",
        )
        assertTrue(partial.speedKmh.isNaN())
        assertTrue(partial.precipAmount.isNaN())
        assertEquals("", partial.humidity)
        assertThrows(WeatherServiceException::class.java) { client.parseWeather(JSONObject("{}"), "") }
        assertThrows(WeatherServiceException::class.java) { client.parseAlerts(JSONObject("{}")) }
        assertTrue(client.parseAlerts(JSONObject("""{"alerts":[]}""")).isEmpty())
        assertTrue(client.parseAlerts(JSONObject("""{"metadata":{"zeroResult":true}}""")).isEmpty())
    }

    @Test
    fun officialAlertTextInstructionsAndPublisherArePreservedExactly() {
        val alert = QWeatherClient().parseAlerts(JSONObject(ALERT_JSON)).single()
        assertEquals("warning-001", alert.id)
        assertEquals("暴雨橙色预警信号", alert.headline)
        assertEquals("暴雨", alert.eventType)
        assertEquals("橙色预警", alert.severityLabel)
        assertEquals("预计未来 3 小时局地降雨量将达 50 毫米。\n请注意防范。", alert.description)
        assertEquals("暂停低洼地区的户外作业。", alert.instruction)
        assertEquals("当地气象台", alert.senderName)
    }

    @Test
    fun requestsUseHttpsAndAnApiKeyHeaderWithEncodedCityAndAlwaysReleaseConnections() {
        val transport = FakeTransport(
            FakeResponse(GEO_JSON), FakeResponse(WEATHER_JSON), FakeResponse(ALERT_JSON),
        )
        val result = QWeatherClient(transport::open).fetch(
            "https://$HOST/", " $TEST_KEY ", "北京 东城", Double.NaN, Double.NaN,
        )
        assertEquals("北京", result.weather.cityName)
        assertEquals(1, result.alerts.size)
        assertEquals(3, transport.connections.size)
        assertTrue(URLDecoder.decode(transport.connections[0].url.query, "UTF-8").contains("location=北京 东城"))
        assertEquals("/weather/v1/current/39.9200/116.4100", transport.connections[1].url.path)
        assertEquals("/weatheralert/v1/current/39.9200/116.4100", transport.connections[2].url.path)
        transport.connections.forEach { connection ->
            assertEquals("https", connection.url.protocol)
            assertEquals(HOST, connection.url.host)
            assertEquals(TEST_KEY, connection.getRequestProperty("X-QW-Api-Key"))
            assertEquals("application/json", connection.getRequestProperty("Accept"))
            assertFalse(connection.url.toString().contains(TEST_KEY))
            assertFalse(connection.url.query.orEmpty().contains("key="))
            assertFalse(connection.instanceFollowRedirects)
            assertTrue(connection.disconnected)
            assertTrue(connection.responseStream.closed)
        }
    }

    @Test
    fun gzipResponsesAreDecodedBeforeParsing() {
        val transport = FakeTransport(
            FakeResponse(GEO_JSON, gzip = true),
            FakeResponse(WEATHER_JSON, gzip = true),
            FakeResponse("""{"alerts":[]}""", gzip = true),
        )
        val result = QWeatherClient(transport::open).fetch(HOST, TEST_KEY, "北京", Double.NaN, Double.NaN)
        assertEquals("小雨", result.weather.condition)
        assertEquals(18f, result.weather.speedKmh, 0.0001f)
        assertTrue(result.alerts.isEmpty())
        assertTrue(result.alertMessage.isEmpty())
        assertTrue(transport.connections.all { it.disconnected && it.responseStream.closed })
    }

    @Test
    fun redirectsAreRejectedWithoutReadingOrFollowingTheTarget() {
        val transport = FakeTransport(FakeResponse("", status = 302, redirect = "https://other.example/"))
        val error = assertThrows(WeatherServiceException::class.java) {
            QWeatherClient(transport::open).fetch(HOST, TEST_KEY, "北京", Double.NaN, Double.NaN)
        }
        assertTrue(error.displayMessage.contains("重定向"))
        assertFalse(error.displayMessage.contains(TEST_KEY))
        assertEquals(1, transport.connections.size)
        assertFalse(transport.connections.single().instanceFollowRedirects)
        assertFalse(transport.connections.single().bodyRequested)
        assertTrue(transport.connections.single().disconnected)
    }

    @Test
    fun anAlertPermissionFailureDoesNotDiscardWeatherOrPretendAlertsWereChecked() {
        val transport = FakeTransport(
            FakeResponse(GEO_JSON), FakeResponse(WEATHER_JSON), FakeResponse("", status = 403),
        )
        val result = QWeatherClient(transport::open).fetch(HOST, TEST_KEY, "北京", Double.NaN, Double.NaN)
        assertEquals(26.5f, result.weather.tempC, 0.0001f)
        assertTrue(result.alerts.isEmpty())
        assertTrue(result.alertMessage.startsWith("预警暂不可用"))
        assertTrue(result.alertMessage.contains("权限"))
        assertFalse(result.alertMessage.contains(TEST_KEY))
        assertTrue(transport.connections.all { it.disconnected })
    }

    @Test
    fun automaticLocationUsesRiderCoordinatesInsteadOfTheCityCenterReturnedByLookup() {
        val transport = FakeTransport(FakeResponse(GEO_JSON), FakeResponse(WEATHER_JSON))
        QWeatherClient(transport::open).fetch(
            HOST, TEST_KEY, "", 31.1234, 118.5678, includeAlerts = false,
        )
        assertEquals("/weather/v1/current/31.1234/118.5678", transport.connections[1].url.path)
    }

    private data class FakeResponse(
        val text: String,
        val status: Int = 200,
        val gzip: Boolean = false,
        val redirect: String? = null,
    )

    private class FakeTransport(vararg responses: FakeResponse) {
        private val queuedResponses = ArrayDeque(responses.toList())
        val connections = mutableListOf<FakeConnection>()

        fun open(url: URL): HttpsURLConnection {
            check(queuedResponses.isNotEmpty()) { "Unexpected extra HTTP request" }
            return FakeConnection(url, queuedResponses.removeFirst()).also(connections::add)
        }
    }

    private class TrackedInputStream(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var closed = false
        override fun close() {
            closed = true
            super.close()
        }
    }

    private class FakeConnection(url: URL, private val response: FakeResponse) : HttpsURLConnection(url) {
        var disconnected = false
        var bodyRequested = false
        val responseStream = TrackedInputStream(
            if (response.gzip) ByteArrayOutputStream().use { buffer ->
                GZIPOutputStream(buffer).use { it.write(response.text.toByteArray(Charsets.UTF_8)) }
                buffer.toByteArray()
            } else response.text.toByteArray(Charsets.UTF_8),
        )

        override fun getResponseCode(): Int = response.status
        override fun getInputStream(): InputStream {
            bodyRequested = true
            return responseStream
        }
        override fun getContentEncoding(): String? = if (response.gzip) "gzip" else null
        override fun getHeaderField(name: String?): String? =
            if (name.equals("Location", ignoreCase = true)) response.redirect else null
        override fun disconnect() { disconnected = true }
        override fun usingProxy(): Boolean = false
        override fun connect() = Unit
        override fun getCipherSuite(): String = "TLS_FAKE"
        override fun getLocalCertificates(): Array<Certificate>? = null
        override fun getServerCertificates(): Array<Certificate> = emptyArray()
    }

    private companion object {
        const val HOST = "example.qweatherapi.com"
        const val TEST_KEY = "test-key-not-a-real-credential"
        const val GEO_JSON = """{
            "code":"200",
            "location":[{"name":"北京","adm2":"北京","lat":"39.92","lon":"116.41"}]
        }"""
        const val WEATHER_JSON = """{
            "condition":{"text":"小雨","code":"305"},
            "temperature":{"value":26.5,"unit":"°C"},
            "humidity":0.69,
            "wind":{"direction":{"degree":225},"speed":{"value":5,"unit":"m/s"},"scale":3},
            "precipitation":{"type":"rain","amount":{"value":2.5,"unit":"mm"}}
        }"""
        const val ALERT_JSON = """{
            "alerts":[{
                "id":"warning-001",
                "headline":"暴雨橙色预警信号",
                "eventType":{"name":"暴雨"},
                "color":{"code":"orange"},
                "severity":"severe",
                "description":"预计未来 3 小时局地降雨量将达 50 毫米。\n请注意防范。",
                "instruction":"暂停低洼地区的户外作业。",
                "senderName":"当地气象台"
            }]
        }"""
    }
}
