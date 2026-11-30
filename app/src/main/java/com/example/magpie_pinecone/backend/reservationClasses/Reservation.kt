package com.example.magpie_pinecone.backend.reservationClasses

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.jsoizo.kotlincsv.csvWriter
import com.jsoizo.kotlincsv.writer.writeToFile
import java.util.Date
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.contracts.contract


/**
 * Encapsulates the Firestore document id, and information associated with a reservation.
 * Provides a method to bundle reservation data into CSV format.
 * Used in Entrant and Owner workflows.
 *
 * @property ID The id of the reservation
 * @property entrantID The id of the entrant who booked this reservation.
 * @property ownerID The id of the owner of the campsite of this reservation.
 * @property campsiteID The id of the campsite of this reservation.
 * @property startDate The start date of this reservation.
 * @property endDate The end date of this reservation.
 * @property numGuests The number of guests in this reservation.
 * @property termsAndConditions The terms and conditions of this reservation.
 * @property isCancelled Whether the reservation was cancelled or not
 * @constructor Creates a Reservation.
 */
class Reservation(
    var ID: String = "",
    var entrantID: String = "",
    var ownerID: String = "",
    var campsiteID: String = "",
    var startDate: Date = Date(),
    var endDate: Date = Date(),
    var numGuests: Int = 0,
    var termsAndConditions: Boolean = false,
    var isCancelled: Boolean = false
) {
    /**
     * Returns reservation details formatted for CSV
     */
    fun returnCSVDetails(onCSVDetails: (List<List<String>>) -> Unit) {
        val campsiteDB = CampsiteDB()
        val userDB = UserDB()

        var campsite: Campsite?
        var entrant: User?
        var owner: User?

        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        campsiteDB.readCampsite(campsiteID) { c ->
            campsite = c

            userDB.readUser(entrantID) { e ->
                entrant = e

                userDB.readUser(ownerID) { o ->
                    owner = o

                    val ownerName = owner?.name ?: "Unknown"
                    val entrantName = entrant?.name ?: "Unknown"
                    val campsiteName = campsite?.name ?: "Unknown"

                    val rows = listOf(
                        listOf("Entrant", "Owner", "Campsite", "StartDate", "EndDate", "NumGuests", "Cancelled"),
                        listOfNotNull(
                            entrantName,
                            ownerName,
                            campsiteName,
                            formatter.format(startDate),
                            formatter.format(endDate),
                            numGuests.toString(),
                            isCancelled.toString()
                        )
                    )

                    onCSVDetails(rows)
                }
            }
        }
    }
}