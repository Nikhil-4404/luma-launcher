package app.cineproj.luma

import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class WeatherTest {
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
}
