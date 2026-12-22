package app.cineproj.luma

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class PerformanceTest {
    @Test fun localSearchPrioritizesPrefixesWithoutChangingCatalogOrder(){
        val apps=listOf("A Café","Café","Café Pro","Town Cafe").map {Entry(it,it)}
        assertSame(apps,visibleApps(apps,emptySet(),emptyMap()))
        assertSame(apps,matching(apps,'?',"  ",emptyList()))
        assertEquals(listOf("Café","Café Pro","A Café","Town Cafe"),
            matching(apps,'?'," cAfÉ ",emptyList()).map {it.title})
        val list=AppDirectory(apps,listOf("Café","missing","Café","Town Cafe"))
        assertEquals(listOf("Café","Town Cafe"),list.favorites.map {it.id})
        assertEquals(list.rows.size,list.rows.distinctBy {it.id}.size)
    }

    @Test fun catalogBatchReplacesAllChangedActivitiesAndKeepsUnchangedEntries(){
        val apps=listOf(Entry("keep/A","Alpha"),Entry("update/A","Beta"),Entry("remove/A","Removed"))
        val calls=mutableListOf<String?>()
        val queue=CatalogUpdates()
        queue.changed(arrayOf("update","remove","update"))
        val changed=queue.drain(true)
        val result=readCatalog(apps,changed){pkg->
            calls.add(pkg)
            if(pkg=="update"){
                queue.changed(arrayOf("later"))
                listOf(Entry("update/A","Zulu"),Entry("update/B","Bravo"),Entry("update/B","Bravo"))
            }else emptyList()
        }
        assertEquals(listOf("update","remove"),calls)
        assertSame(apps.first(),result.first())
        assertEquals(listOf("Alpha","Bravo","Zulu"),result.map {it.title})
        assertEquals(setOf("later"),queue.drain(true))
        assertFalse(queue.pending)
    }

    @Test fun fullScansWinAtStartupOnRetryAndDuringLargeBatches(){
        val queue=CatalogUpdates()
        queue.changed(arrayOf("one"))
        assertNull(queue.drain(false))
        queue.refresh()
        queue.changed(arrayOf("two"))
        assertNull(queue.drain(true))
        queue.changed(Array(15){"p$it"})
        val sample=List(300){ Entry("p$it/main","App $it") }
        var reads=0
        val catalog=readCatalog(emptyList(),queue.drain(true)){
            reads++
            assertNull(it)
            sample+sample.first()
        }
        assertEquals(1,reads)
        assertEquals(300,catalog.size)
        assertFalse(queue.pending)
        assertEquals("p219/main",matching(catalog,'?',"App 219",emptyList()).single().id)
    }

    @Test fun weatherSharesRequestsAndExpiresOrRefreshes()=runBlocking {
        var clock=0L
        val calls=AtomicInteger()
        val cache=ForecastCache({clock}){city->Forecast(city,calls.incrementAndGet(),emptyList())}
        val results=List(6){async {cache.get("First")}}.awaitAll()
        assertEquals(1,calls.get())
        assertEquals(1,results.distinct().size)
        clock=7_199_999L
        assertEquals(1,cache.get("First").forecast?.degrees)
        clock++
        assertEquals(2,cache.get("First").forecast?.degrees)
        assertEquals(3,cache.get("Second").forecast?.degrees)
        cache.clear()
        assertEquals(4,cache.get("Second").forecast?.degrees)
    }

    @Test fun failedWeatherDoesNotLoopAndCanBeRetried()=runBlocking {
        var clock=0L
        val calls=AtomicInteger()
        val cache=ForecastCache({clock}){city->
            if(calls.incrementAndGet()<3)error("offline")
            Forecast(city,10,emptyList())
        }
        repeat(4){assertNull(cache.get("Test").forecast)}
        assertEquals(1,calls.get())
        clock=900_000L
        assertNull(cache.get("Test").forecast)
        cache.clear()
        assertEquals(10,cache.get("Test").forecast?.degrees)
    }
}
