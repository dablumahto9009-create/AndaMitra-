package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firebase.CloudSyncRepository
import com.example.data.local.DailyLogEntity
import com.example.data.local.EggSaleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeedStockTransactionEntity
import com.example.data.local.ShedEntity
import com.example.data.local.TraderPaymentEntity
import com.example.data.local.VaccinationEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CloudSyncRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun upsertAndFetchAllEntities_authenticatedOwner_succeeds() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = CloudSyncRepository(firestore, auth)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.upsertFarmProfile("Balaji Farm", "Ramesh", "hi")

            val shed = ShedEntity(
                id = 101L,
                name = "Shed 1",
                breed = "BV300",
                hatchDateEpochDay = 20300L,
                initialBirds = 5000,
                currentLiveBirds = 4975,
                birdPurchaseCostInr = 1100000.0,
                isActive = true
            )
            repository.upsertShed(shed)

            val log = DailyLogEntity(
                id = 201L,
                shedId = 101L,
                dateEpochDay = 20500L,
                goodEggsTotal = 4200,
                crackedEggs = 10,
                smallEggs = 15,
                feedBagsConsumed = 11.0,
                mortalityCount = 1,
                waterLiters = 1100.0,
                notes = "Normal"
            )
            repository.upsertDailyLog(log)

            val feedTx = FeedStockTransactionEntity(
                id = 301L,
                dateEpochDay = 20500L,
                feedType = "Layer Mash",
                deltaKg = 2500.0,
                costInr = 75000.0,
                notes = "50 bags"
            )
            repository.upsertFeedTx(feedTx)

            val sale = EggSaleEntity(
                id = 401L,
                dateEpochDay = 20500L,
                traderName = "Gupta Traders",
                traderPhone = "9876543210",
                eggGrade = "STANDARD",
                petiCount = 10,
                trayCount = 0,
                looseCount = 0,
                totalEggs = 2100,
                rateType = "PER_PETI",
                rateInr = 1150.0,
                totalBillInr = 11500.0,
                amountPaidInr = 8000.0,
                notes = "Part paid"
            )
            repository.upsertEggSale(sale)

            val payment = TraderPaymentEntity(
                id = 501L,
                traderName = "Gupta Traders",
                dateEpochDay = 20501L,
                amountInr = 3500.0,
                notes = "UPI"
            )
            repository.upsertTraderPayment(payment)

            val expense = ExpenseEntity(
                id = 601L,
                dateEpochDay = 20500L,
                category = "FEED",
                amountInr = 75000.0,
                feedBagsPurchased = 50.0,
                feedType = "Layer Mash",
                description = "Monthly feed"
            )
            repository.upsertExpense(expense)

            val vaccination = VaccinationEntity(
                id = 701L,
                shedId = 101L,
                title = "Lasota Booster",
                vaccineDetails = "Drinking water",
                dueDateEpochDay = 20510L,
                targetWeek = 28,
                isCompleted = false,
                isCustom = false
            )
            repository.upsertVaccination(vaccination)

            assertTrue(repository.fetchSheds().any { it.localId == 101L })
            assertTrue(repository.fetchDailyLogs().any { it.localId == 201L })
            assertTrue(repository.fetchFeedTx().any { it.localId == 301L })
            assertTrue(repository.fetchEggSales().any { it.localId == 401L })
            assertTrue(repository.fetchTraderPayments().any { it.localId == 501L })
            assertTrue(repository.fetchExpenses().any { it.localId == 601L })
            assertTrue(repository.fetchVaccinations().any { it.localId == 701L })
        }
    }

    @Test
    fun observeSheds_authenticatedOwner_emitsRealtimeUpdates() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = CloudSyncRepository(firestore, auth)

        val shed = ShedEntity(
            id = 102L,
            name = "Shed 2",
            breed = "LOHMANN_BROWN",
            hatchDateEpochDay = 20400L,
            initialBirds = 3000,
            currentLiveBirds = 2990,
            birdPurchaseCostInr = 650000.0,
            isActive = true
        )
        withTimeout(DEFAULT_TIMEOUT_MS) { repository.upsertShed(shed) }

        val emitted = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeSheds().first { list -> list.any { it.localId == 102L } }
        }
        assertTrue(emitted.any { it.localId == 102L && it.name == "Shed 2" })
    }

    @Test
    fun crossUserRead_bobCannotReadAliceShed_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = CloudSyncRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.upsertShed(
                ShedEntity(
                    id = 103L,
                    name = "Alice Private Shed",
                    breed = "BV300",
                    hatchDateEpochDay = 20400L,
                    initialBirds = 1000,
                    currentLiveBirds = 1000,
                    birdPurchaseCostInr = 200000.0
                )
            )
        }

        signInTestUser(BOB_EMAIL)
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("sheds").document("shed_103")
                    .get().await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's shed")
        } catch (e: Exception) {
            val firestoreEx = e.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $e", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    @Test
    fun unauthenticatedAccess_rejectedByClientAndSecurityRules() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        auth.signOut()
        val repository = CloudSyncRepository(firestore, auth)

        // Repository auth gate fails fast without making unauthenticated Firestore call
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                repository.observeSheds().first()
            }
            fail("Expected IllegalStateException when signed out")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("signed in") == true)
        }

        // Direct Firestore call without auth must be rejected with PERMISSION_DENIED by rules
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("sheds").get().await()
            }
            fail("Expected PERMISSION_DENIED for direct unauthenticated Firestore read")
        } catch (e: Exception) {
            val firestoreEx = e.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $e", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice_farmer@test.com"
        const val BOB_EMAIL = "bob_farmer@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
