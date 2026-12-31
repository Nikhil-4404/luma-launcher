package app.cineproj.luma

import java.time.LocalDateTime
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class WeatherTest {
    @Test fun savedCityUsesOnlyItsIdentifierAndRejectsMismatches(){
        val uk=WeatherPlace(1,"London","England, United Kingdom",51.5,-0.12)
        val ca=WeatherPlace(2,"London","Ontario, Canada",42.98,-81.25)
        assertNotEquals(uk.label,ca.label)
        val noSearch={error("A saved city must never resend its original query")}
        assertEquals(ca,resolvePlace(2,noSearch){assertEquals(2,it);ca})
        assertNull(resolvePlace(2,noSearch){uk})
        assertNull(resolvePlace(2,noSearch){null})
        assertNull(resolvePlace(2,noSearch){ca.copy(latitude=Double.NaN)})
        assertNull(resolvePlace(-1,noSearch){error("Invalid ID")})
        assertEquals(uk,resolvePlace(0,{listOf(uk,ca)}){error("Legacy city has no ID")})
        assertNull(resolvePlace(0,{emptyList()}){error("Legacy city has no ID")})
        assertTrue(uk.valid())
        assertFalse(ca.copy(id=0).valid())
        assertFalse(uk.copy(latitude=Double.NaN).valid())
        assertFalse(uk.copy(longitude=181.0).valid())
    }

    @Test fun weatherUnitsRoundOnceAfterConvertingAndRemainLocal(){
        assertEquals(32,displayTemperature(0.0,true))
        assertEquals(-40,displayTemperature(-40.0,true))
        assertEquals(33,displayTemperature(0.4,true))
        assertEquals(0,displayTemperature(0.4,false))
        assertEquals(10,displayWind(16.09344,true))
        assertEquals(16,displayWind(16.09344,false))
        val privateKeys=setOf("fahrenheit","windMph","weatherPlaceId","city","weatherAllowed")
        assertTrue(privateKeys.intersect(fileAppearanceKeys(0)+editorKeys).isEmpty())
    }

    @Test fun creditsUseOnlyFixedPublicLinks(){
        assertEquals(listOf("https://open-meteo.com/","https://www.geonames.org/",
            "https://creativecommons.org/licenses/by/4.0/"),WeatherCredit.entries.map{it.url})
    }

    private class FakeConnection:HttpURLConnection(URL("https://example.invalid")){
        val closed=CountDownLatch(1)
        override fun disconnect(){closed.countDown()}
        override fun usingProxy()=false
        override fun connect()=Unit
    }

    @Test fun revocationDisconnectsAndBlocksSecondStepEvenAfterSameCityReenabled(){
        val old=WeatherSession("Mumbai")
        val first=FakeConnection()
        assertThrows(IllegalStateException::class.java){
            old.withConnection(first){
                old.revoke()
                assertTrue(first.closed.await(5,TimeUnit.SECONDS))
            }
        }
        var attempts=0
        assertThrows(IllegalStateException::class.java){
            old.withConnection(FakeConnection()){attempts++}
        }
        assertEquals(0,attempts)
        WeatherSession("Mumbai").withConnection(FakeConnection()){attempts++}
        assertEquals(1,attempts)
    }

    @Test fun clearingDuringFetchDiscardsLateResultForCallerAndCache()=runBlocking{
        val started=CompletableDeferred<Unit>()
        val finish=CountDownLatch(1)
        val cache=ForecastCache({0L}){city->
            started.complete(Unit)
            check(finish.await(5,TimeUnit.SECONDS))
            Forecast(city,27.0,emptyList())
        }
        val pending=async {cache.get("Mumbai")}
        withTimeout(5000){started.await()}
        cache.clear()
        finish.countDown()
        assertNull(pending.await().forecast)
        assertNull(cache.current("Mumbai"))
    }

    @Test fun hourlyStripStartsWithTheNextCityHourAndKeepsProviderOffsets(){
        val start=LocalDateTime.parse("2026-12-31T00:00")
        val now=start.plusHours(23).plusMinutes(45)
        val hours=nextWeatherHours(now,168){start.plusHours(it.toLong()).toString()}
        assertEquals(24,hours.size)
        assertEquals(24 to LocalDateTime.parse("2027-01-01T00:00"),hours.first())
        assertEquals(47 to LocalDateTime.parse("2027-01-01T23:00"),hours.last())
        assertEquals(15*60_000L,untilNextHour(now))
        assertEquals(60_000L,untilNextHour(now.plusMinutes(14).plusSeconds(59)))
    }
    @Test fun invalidAndMissingReadingsNeverMasqueradeAsZero(){
        for(value in listOf(Double.NaN,Double.POSITIVE_INFINITY,-1.0,101.0)){
            assertNull(weatherReading(value,0..100))
        }
        assertEquals(0,weatherReading(0.0,0..100))
        assertEquals(-12,weatherReading(-11.7,-120..80))
    }
    @Test(expected=IllegalArgumentException::class) fun staleTimelineCannotBeDisplayedAsTomorrow(){
        nextWeatherHours(LocalDateTime.parse("2027-01-01T00:00"),24){"2026-12-31T23:00"}
    }

    @Test fun failedRefreshKeepsOnlyTheRequestedCityAndRecovers()=runBlocking {
        var now=0L
        var online=true
        var calls=0
        val cache=ForecastCache({now}){city->
            calls++
            check(online)
            Forecast(city,20.0+calls,emptyList(),refreshed=LocalDateTime.parse("2026-12-31T12:00").plusMinutes(calls.toLong()))
        }
        val first=cache.get("Mumbai")
        online=false
        cache.invalidate()
        val saved=cache.get("Mumbai")
        assertEquals(first.forecast!!.copy(stale=true),saved.forecast)
        assertEquals(60_000L,saved.expires)
        assertEquals(saved,cache.get("Mumbai"))
        assertEquals(2,calls)
        now=saved.expires
        val repeated=cache.get("Mumbai")
        assertEquals(now+15*60_000L,repeated.expires)
        assertEquals(first.validUntil,repeated.validUntil)
        online=true
        now=repeated.expires
        val recovered=cache.get("Mumbai").forecast!!
        assertFalse(recovered.stale)
        assertEquals(24.0,recovered.degrees,0.0)
        assertNotEquals(saved.forecast!!.refreshed,recovered.refreshed)
        online=false
        assertNull(cache.current("London"))
        assertNull(cache.get("London").forecast)
        assertNull(cache.current("Mumbai"))
    }

    @Test fun staleDataCannotSurviveItsDeadlineOrWeatherOff()=runBlocking{
        var now=0L
        var online=true
        val cache=ForecastCache({now}){city->check(online);Forecast(city,25.0,emptyList())}
        val deadline=cache.get("Mumbai").validUntil
        now=deadline-2000L
        online=false
        cache.invalidate()
        assertEquals(deadline,cache.get("Mumbai").expires)
        assertTrue(cache.current("Mumbai")!!.stale)
        now=deadline
        assertNull(cache.current("Mumbai"))
        assertNull(cache.get("Mumbai").forecast)
        online=true
        cache.invalidate()
        assertNotNull(cache.get("Mumbai").forecast)
        cache.clear()
        assertNull(cache.current("Mumbai"))
    }

    @Test fun ageStopsAtCityMidnightAndFollowsSpringClockJump(){
        val late=ZonedDateTime.parse("2026-12-31T23:55:00+05:30[Asia/Kolkata]")
        val evening=late.toLocalDateTime().minusMinutes(15)
        assertEquals(300_000L,forecastLifetime(evening,late))
        assertEquals(0L,forecastLifetime(evening,late.plusMinutes(5)))
        assertEquals(0L,forecastLifetime(evening.minusHours(2),late))
        val after=ZonedDateTime.parse("2026-03-08T03:10:00-04:00[America/New_York]")
        assertEquals(100*60_000L,forecastLifetime(LocalDateTime.parse("2026-03-08T01:50:00"),after))
    }
}
