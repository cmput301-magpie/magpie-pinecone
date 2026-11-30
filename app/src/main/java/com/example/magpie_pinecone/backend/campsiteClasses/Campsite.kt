package com.example.magpie_pinecone.backend.campsiteClasses
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import java.util.Date
import java.util.Calendar
import com.google.firebase.firestore.GeoPoint

/**
 * Encapsulates the Firestore document id and information
 * associated with a campsite.
 * Used in Entrant, Owner, and Admin workflows.
 *
 * @property ID The ID of this campsite.
 * @property name The name of this campsite.
 * @property location The location of this campsite.
 * @property maxOccupancy The maximum number of guests that can occupy this campsite.
 * @property price The price of renting this campsite for one day.
 * @property rating The average rating of this campsite (rating = ratingTotal / ratingCount)
 * @property images The images associated with this campsite.
 * @property rulesAndPolicy The rules and policy of this campsite.
 * @property availableDates The dates that are unbooked and are currently available to reserve.
 * @property bookedDates The dates that are booked and are currently unavailable to reserve.
 * @property ownerId The owner that owns this campsite.
 * @property QRCode The QRCode that links to the campsite details screen associated with this campsite.
 * @property description The description of this campsite
 * @property amenities The amenities of this campsite
 * @property mapLocation The map location of this campsite.
 * @property tags The tags associated with this campsite
 * @property ratingTotal The sum of all review ratings
 * @property ratingCount The number of reviews
 * @constructor Creates a campsite class
 */


class Campsite(
    var ID: String = "",
    var name: String = "",
    var location: String = "",
    var maxOccupancy: Int = 0,
    var price: Double = 0.0,
    var rating: Double = 0.0,
    var images: MutableList<ImageData> = mutableListOf(),
    var rulesAndPolicy: String = "",
    var availableDates: MutableList<Date> = mutableListOf(),
    var bookedDates: MutableList<Date> = mutableListOf(),
    var ownerId: String = "",
//    var QRCode: QRCode,
    var description: String = "",
//    var amenities: String = "",
    var mapLocation: GeoPoint? = null,
    var tags: List<String> = emptyList(),
    var ratingTotal: Int = 0,
    var ratingCount: Int = 0    // Number of reviews; rating = ratingTotal / ratingCount
) {
    init{
        if (availableDates.isEmpty() && bookedDates.isEmpty()) {
            addAvailableDates()
        }
    }
    // the following function was created using anthropic claude, "how to make a function add every day for the next 90 days using java util date and java util calendar", 2026-11-28
    fun addAvailableDates(){
        val calendar = Calendar.getInstance()

        // Strip the time so every Date is midnight of that day
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        for (i in 0 until 90) {
            val date = calendar.time
            if (date !in availableDates && date !in bookedDates) {
                availableDates.add(date)
            }
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
    }
}