package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class GlanceTest {
    private val today=LocalDate.of(2026,12,29)
    private val now=today.atTime(9,30)

    @Test fun batteryUsesReportedScaleAndOmitsInvalidReadings(){
        assertEquals(0,batteryPercent(0,100))
        assertEquals(67,batteryPercent(2,3))
        assertEquals(100,batteryPercent(255,255))
        assertNull(batteryPercent(50,0))
        assertNull(batteryPercent(-1,100))
        assertNull(batteryPercent(101,100))
    }

    @Test fun agendaCoversLocalAndUtcDatesAcrossOffsetChanges(){
        val sunday=LocalDate.of(2026,3,8)
        val utcStart=sunday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val utcEnd=utcStart+7*86_400_000L
        assertEquals(utcStart to utcEnd,agendaBounds(sunday,ZoneOffset.UTC))
        assertEquals(utcStart to (utcEnd+7*3_600_000L),agendaBounds(sunday,ZoneId.of("America/Los_Angeles")))
        assertEquals((utcStart-330*60_000L) to utcEnd,agendaBounds(sunday,ZoneId.of("Asia/Kolkata")))
    }

    @Test fun timedMeetingTakesPriorityUntilItsEnd(){
        val event=AgendaEvent(now.minusMinutes(5),now.plusMinutes(5),false,"Standup")
        val allDay=AgendaEvent(today.atStartOfDay(),today.plusDays(1).atStartOfDay(),true,"Busy")
        val items=listOf(allDay,event)
        assertEquals("Now  ·  Standup",nextLabel(items,now,true))
        assertEquals("All day  ·  Busy",nextLabel(items,event.end,true))
    }

    @Test fun timeSensitiveClock(){
        assertEquals(listOf("Good night","Good morning","Good afternoon","Good evening","Good night"),
            listOf(4,5,12,17,22).map(::greeting))
        assertEquals("No alarm",alarmText(now,null,true))
        assertEquals("No alarm",alarmText(now,now.minusSeconds(1),false))
        assertEquals("Alarm · Tomorrow 07:20",alarmText(now,today.plusDays(1).atTime(7,20),true))
    }

    @Test fun allDayDatesUseUtcAndEndExclusively(){
        val start=today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val event=agendaEvent(start,start+86400000,true,"Busy",ZoneId.of("America/Los_Angeles"))
        assertTrue(event.on(today))
        assertFalse(event.on(today.minusDays(1)))
        assertFalse(event.on(today.plusDays(1)))
        assertEquals("All day",event.time(today,true))
        assertEquals("All day  ·  Busy",nextLabel(listOf(event),now,true))
    }

    @Test fun agendaHandlesOvernightAndOngoingMeetings(){
        val meeting=AgendaEvent(now.minusHours(12),now.plusHours(1),false,"Handover")
        assertTrue(meeting.on(today.minusDays(1)))
        assertEquals("Until 10:30",meeting.time(today,true))
        assertEquals("Now  ·  Handover",nextLabel(listOf(meeting),now,true))
        assertNull(nextLabel(listOf(meeting),now.plusHours(1),true))
    }

    @Test fun switchingAtMidnightAndOnReversedSchedules(){
        assertTrue(nightPeriod(419,420,1140))
        assertFalse(nightPeriod(420,420,1140))
        assertTrue(nightPeriod(1140,420,1140))
        assertTrue(nightPeriod(420,1140,420))
        assertFalse(nightPeriod(1140,1140,420))
        assertEquals(periodKey(today.atTime(23,59),420,1140,true),periodKey(today.plusDays(1).atStartOfDay(),420,1140,true))
        assertNotEquals(periodKey(now,420,1140,false),periodKey(now.plusDays(1),420,1140,false))
    }

    @Test fun stylesAndGesturesPreservePrivateChoices(){
        assertTrue(scheduledKeys.intersect(setOf("lockArt","wall","pins","pinGroups","iconChoices","timeTarget","hidden","frequentApps","city","event","concealEvent","hold","swipeUp")).isEmpty())
        assertTrue(editorKeys.containsAll(scheduledKeys))
        assertTrue(clockKeys.containsAll(setOf("showBattery","showAlarm","showGreeting")))
        assertTrue(sectionKeys(Page.MENU,2).containsAll(setOf("swipeLeft","swipeRight","doubleTap")))
        for(id in 10..14)assertEquals(id,validGesture(id,3))
        for(id in 5..9)assertEquals(3,validGesture(id,3))
    }
}
