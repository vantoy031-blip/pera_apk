package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.CardAndReportRenderer
import com.example.data.export.CardAspectMode
import com.example.data.export.CardTemplate
import com.example.data.export.DebtCardConfig
import com.example.data.export.ExportBackupService
import com.example.data.export.IndividualReportOptions
import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class ExampleRobolectricTest {

    @Test
    fun `app name and developer credit match brand spec`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PARA", context.getString(R.string.app_name))
        assertEquals("Inaya's Home Software", context.getString(R.string.developer_name))
        assertEquals("হিসাবের প্যারা, এবার কন্ট্রোলে!", context.getString(R.string.brand_slogan))
    }

    @Test
    fun `backup json roundtrip validates and preserves poisha integrity`() {
        val people = listOf(PersonEntity(id = 1L, fullName = "Rahim"))
        val txs = listOf(
            TransactionEntity(
                id = 10L, personId = 1L, type = TransactionType.LENT.name,
                amountPoisha = 750_050L, timestamp = 1_700_000_000_000L,
                note = "Test", idempotencyKey = "k_10"
            )
        )
        val json = ExportBackupService.buildBackupJson(people, txs, emptyList(), emptyList())
        val parsed = ExportBackupService.parseAndValidateBackupJson(json)
        assertTrue(parsed.isSuccess)
        assertEquals(750_050L, parsed.getOrThrow().transactions.first().amountPoisha)

        val bad = ExportBackupService.parseAndValidateBackupJson("{\"app\":\"FAKE\"}")
        assertTrue(bad.isFailure)
    }

    @Test
    fun `card templates match spec and renderer utilities sanitize properly`() {
        assertEquals(6, CardTemplate.entries.size)
        assertEquals("ভাই, আপনার প্যারা এখনো বাকি! 😂", CardTemplate.FUNNY_REMINDER.defaultHeadline)
        assertEquals("প্রিয় বন্ধু, পাওনাটা মনে আছে তো?", CardTemplate.FRIENDLY_NOTICE.defaultHeadline)
        assertEquals("টাকা ফেরত দিন, প্যারা কমান!", CardTemplate.MONEY_RECOVERY.defaultHeadline)
        assertEquals("BREAKING NEWS: টাকা এখনো ফেরত আসেনি!", CardTemplate.COMIC_NOTICE.defaultHeadline)
        assertEquals("১০০% ক্লিয়ার!", CardTemplate.HAPPY_REPAYMENT.badgeText)

        assertEquals("১২৩৪৫", CardAndReportRenderer.toBnDigits("12345"))
        assertEquals("Rahim_Uddin", CardAndReportRenderer.sanitizeFileName("Rahim / Uddin!!"))
        assertEquals("Member", CardAndReportRenderer.sanitizeFileName("বাংলা নাম"))
    }

    @Test
    fun `individual report and funny card render exact target dimensions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val person = PersonEntity(id = 7L, fullName = "Karim", phoneNumber = "01700000000", notes = "Friend")
        val txs = listOf(
            TransactionEntity(
                id = 1L, personId = 7L, type = TransactionType.LENT.name,
                amountPoisha = 200_000L, timestamp = 1_700_000_000_000L,
                note = "Tea & lunch", idempotencyKey = "t_1"
            ),
            TransactionEntity(
                id = 2L, personId = 7L, type = TransactionType.RECEIVED.name,
                amountPoisha = 50_000L, timestamp = 1_700_086_400_000L,
                note = "Partial", idempotencyKey = "t_2"
            ),
            // Foreign person record must never mix into Karim's report
            TransactionEntity(
                id = 3L, personId = 99L, type = TransactionType.LENT.name,
                amountPoisha = 9_900_000L, timestamp = 1_700_090_000_000L,
                note = "Other person", idempotencyKey = "t_3"
            )
        )
        val reportBmp = CardAndReportRenderer.renderIndividualReportBitmap(
            context = context,
            person = person,
            transactions = txs,
            options = IndividualReportOptions(),
            currencySymbol = "৳"
        )
        assertEquals(1080, reportBmp.width)
        assertEquals(1350, reportBmp.height)
        reportBmp.recycle()

        val summary = CalculationEngine.calculatePersonSummary(person, txs)
        assertEquals(200_000L, summary.totalLentPoisha)
        assertEquals(50_000L, summary.totalReceivedPoisha)
        assertEquals(150_000L, summary.receivableRemainingPoisha)

        val portraitCard = CardAndReportRenderer.renderFunnyDebtCardBitmap(
            context = context,
            person = person,
            summary = summary,
            dueDate = 1_700_500_000_000L,
            config = DebtCardConfig(personId = person.id, aspectMode = CardAspectMode.PORTRAIT),
            currencySymbol = "৳"
        )
        assertEquals(1080, portraitCard.width)
        assertEquals(1350, portraitCard.height)
        portraitCard.recycle()

        val squareCard = CardAndReportRenderer.renderFunnyDebtCardBitmap(
            context = context,
            person = person,
            summary = summary,
            dueDate = null,
            config = DebtCardConfig(personId = person.id, aspectMode = CardAspectMode.SQUARE),
            currencySymbol = "৳"
        )
        assertEquals(1080, squareCard.width)
        assertEquals(1080, squareCard.height)
        squareCard.recycle()
    }
}
