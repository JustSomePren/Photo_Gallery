package com.justsomepren.gallery.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripFinderTest {
    private val places = Places.get(ApplicationProvider.getApplicationContext<Context>())
    private val brno = 49.195 to 16.608
    private val taipei = 25.05 to 121.53
    private val prague = 50.08 to 14.42

    private fun spots(from: LocalDate, days: Int, at: Pair<Double, Double>, perDay: Int = 5) =
        (0 until days).flatMap { d ->
            List(perDay) { i -> Spot(from.plusDays(d.toLong()).toEpochDay(), at.first + i * 0.001, at.second) }
        }

    @Test
    fun nearestCityAndCountryNames() {
        assertEquals("Taipei", places.nearest(taipei.first, taipei.second)?.name)
        assertEquals("Brno", places.nearest(brno.first, brno.second)?.name)
        assertEquals("Tchaj-wan", countryName("TW"))
    }

    @Test
    fun findsTripsAbroadAndAtHomeButNotOrdinaryDays() {
        val all = spots(LocalDate.of(2025, 9, 1), 30, brno) +
            spots(LocalDate.of(2025, 10, 3), 8, taipei) +
            spots(LocalDate.of(2025, 10, 11), 20, brno) +
            // A day in Prague with plenty of photos counts too…
            spots(LocalDate.of(2025, 11, 2), 1, prague, perDay = 12) +
            spots(LocalDate.of(2025, 11, 3), 10, brno) +
            // …a quick stop with two photos does not.
            spots(LocalDate.of(2025, 11, 20), 1, prague, perDay = 2)

        val trips = TripFinder.find(all, places)

        assertEquals(listOf("Taipei, Tchaj-wan – říjen 2025", "Prague – listopad 2025"), trips.map { it.name })
        assertEquals(LocalDate.of(2025, 10, 3).toEpochDay(), trips[0].startDay)
        assertEquals(LocalDate.of(2025, 10, 10).toEpochDay(), trips[0].endDay)
    }

    @Test
    fun dayWithoutPhotosInsideTripKeepsItTogether() {
        val all = spots(LocalDate.of(2025, 9, 1), 30, brno) +
            spots(LocalDate.of(2025, 10, 3), 2, taipei) +
            // 5. 10. no photos at all
            spots(LocalDate.of(2025, 10, 6), 2, taipei)
        val trips = TripFinder.find(all, places)
        assertEquals(1, trips.size)
        assertTrue(trips[0].endDay - trips[0].startDay == 4L)
    }

    @Test
    fun noPhotosWithPlaceMeansNoTrips() {
        assertTrue(TripFinder.find(emptyList(), places).isEmpty())
    }

    @Test
    fun afterMovingTheOldTownIsHomeForItsYears() {
        // Lived in Brno in 2024, in Prague from 2025: neither year is one long trip
        val all = spots(LocalDate.of(2024, 3, 1), 60, brno) + spots(LocalDate.of(2025, 3, 1), 90, prague) +
            spots(LocalDate.of(2025, 7, 1), 5, taipei)
        val trips = TripFinder.find(all, places)
        assertEquals(listOf("Taipei, Tchaj-wan – červenec 2025"), trips.map { it.name })
    }

    @Test
    fun tripOverTwoCountriesAndTwoMonths() {
        val vienna = 48.21 to 16.37
        val munich = 48.14 to 11.58
        val all = spots(LocalDate.of(2025, 1, 1), 60, prague) +
            spots(LocalDate.of(2025, 7, 29), 3, vienna) + spots(LocalDate.of(2025, 8, 1), 3, munich)
        val trip = TripFinder.find(all, places).single()
        assertEquals("Rakousko a Německo – červenec–srpen 2025", trip.name)
        assertEquals("Rakousko a Německo", trip.place)
    }

    @Test
    fun monthsOfATrip() {
        val day = { y: Int, m: Int, d: Int -> LocalDate.of(y, m, d).toEpochDay() }
        assertEquals("říjen 2025", TripFinder.months(day(2025, 10, 1), day(2025, 10, 9)))
        assertEquals("prosinec 2024 – leden 2025", TripFinder.months(day(2024, 12, 28), day(2025, 1, 3)))
    }
}
