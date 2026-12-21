package com.example

import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import com.example.domain.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculationEngineTest {

    private fun tx(
        id: Long,
        personId: Long = 1L,
        type: TransactionType,
        taka: String,
        reversed: Boolean = false
    ) = TransactionEntity(
        id = id,
        personId = personId,
        type = type.name,
        amountPoisha = CalculationEngine.parseTakaToPoisha(taka)!!,
        timestamp = 1_700_000_000_000L + id * 1000L,
        isReversed = reversed,
        idempotencyKey = "test_key_$id"
    )

    @Test
    fun `exact arithmetic addition subtraction multiplication division percentage`() {
        assertEquals(0, CalculationEngine.add(BigDecimal("5000"), BigDecimal("2500")).compareTo(BigDecimal("7500")))
        assertEquals(0, CalculationEngine.subtract(BigDecimal("10000"), BigDecimal("3000")).compareTo(BigDecimal("7000")))
        assertEquals(0, CalculationEngine.multiply(BigDecimal("500"), BigDecimal("12")).compareTo(BigDecimal("6000")))
        assertEquals(0, CalculationEngine.divide(BigDecimal("10000"), BigDecimal("4"))!!.compareTo(BigDecimal("2500")))
        assertEquals(0, CalculationEngine.percentageOf(BigDecimal("15"), BigDecimal("10000")).compareTo(BigDecimal("1500")))
    }

    @Test
    fun `zero floating point drift on decimal and poisha math`() {
        val sum = CalculationEngine.add(BigDecimal("0.1"), BigDecimal("0.2"))
        assertEquals("0.3", sum.stripTrailingZeros().toPlainString())
        assertEquals(123456L, CalculationEngine.parseTakaToPoisha("1234.56"))
        assertEquals(500050L, CalculationEngine.parseTakaToPoisha("৫০০০.৫০"))
        assertEquals("৳10,000", CalculationEngine.formatPoisha(1_000_000L))
        assertEquals("৳10,000.50", CalculationEngine.formatPoisha(1_000_050L))
    }

    @Test
    fun `zero division handled safely without NaN or Infinity`() {
        assertNull(CalculationEngine.divide(BigDecimal("5000"), BigDecimal.ZERO))
        assertEquals(0.0, CalculationEngine.safePercentage(5000L, 0L), 0.0)
        assertEquals(0.0, CalculationEngine.safePercentage(0L, 0L), 0.0)
        assertEquals("0%", CalculationEngine.formatPercent(Double.NaN))
        assertEquals("0%", CalculationEngine.formatPercent(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `partial and multiple repayments match exact remaining balance`() {
        val list = listOf(
            tx(1, type = TransactionType.LENT, taka = "10000"),
            tx(2, type = TransactionType.RECEIVED, taka = "2000"),
            tx(3, type = TransactionType.RECEIVED, taka = "3000")
        )
        val summary = CalculationEngine.calculateSummary(list)
        assertEquals(1_000_000L, summary.totalLentPoisha)
        assertEquals(500_000L, summary.totalReceivedPoisha)
        assertEquals(500_000L, summary.totalReceivablePoisha)
        assertEquals(500_000L, summary.netBalancePoisha)
        assertEquals(50.0, summary.receivableRepaidPercent, 0.01)
        assertEquals(50.0, summary.receivableRemainingPercent, 0.01)
    }

    @Test
    fun `rahim and karim example ledgers stay completely separated`() {
        val rahim = PersonEntity(id = 1L, fullName = "Rahim")
        val karim = PersonEntity(id = 2L, fullName = "Karim")
        val txs = listOf(
            tx(1, personId = 1L, type = TransactionType.LENT, taka = "10000"),
            tx(2, personId = 1L, type = TransactionType.RECEIVED, taka = "3000"),
            tx(3, personId = 2L, type = TransactionType.BORROWED, taka = "8000"),
            tx(4, personId = 2L, type = TransactionType.REPAID, taka = "2000")
        )
        val rSum = CalculationEngine.calculatePersonSummary(rahim, txs)
        val kSum = CalculationEngine.calculatePersonSummary(karim, txs)
        assertEquals(700_000L, rSum.receivableRemainingPoisha)
        assertEquals(0L, rSum.payableRemainingPoisha)
        assertEquals(600_000L, kSum.payableRemainingPoisha)
        assertEquals(0L, kSum.receivableRemainingPoisha)

        val overall = CalculationEngine.calculateSummary(txs)
        assertEquals(700_000L, overall.totalReceivablePoisha)
        assertEquals(600_000L, overall.totalPayablePoisha)
        assertEquals(100_000L, overall.netBalancePoisha) // +৳1,000
    }

    @Test
    fun `reversing transaction excludes it from totals`() {
        val txs = listOf(
            tx(1, type = TransactionType.LENT, taka = "10000"),
            tx(2, type = TransactionType.RECEIVED, taka = "3000", reversed = true)
        )
        val summary = CalculationEngine.calculateSummary(txs)
        assertEquals(1_000_000L, summary.totalReceivablePoisha)
        assertEquals(0L, summary.totalReceivedPoisha)
        assertEquals(1, summary.activeTransactionCount)
    }

    @Test
    fun `validation prevents negative zero and over-repayment`() {
        assertNull(CalculationEngine.parseTakaToPoisha("-500"))
        val active = listOf(tx(1, type = TransactionType.LENT, taka = "5000"))

        assertTrue(CalculationEngine.validateTransaction(TransactionType.LENT, 0L, active) is CalculationEngine.ValidationResult.Invalid)
        assertTrue(CalculationEngine.validateTransaction(TransactionType.RECEIVED, 600_000L, active) is CalculationEngine.ValidationResult.Invalid)
        assertTrue(CalculationEngine.validateTransaction(TransactionType.RECEIVED, 500_000L, active) is CalculationEngine.ValidationResult.Valid)
        assertTrue(CalculationEngine.validateTransaction(TransactionType.REPAID, 100_000L, active) is CalculationEngine.ValidationResult.Invalid)
    }

    @Test
    fun `editing loan below received repayments is blocked`() {
        val active = listOf(
            tx(1, type = TransactionType.LENT, taka = "10000"),
            tx(2, type = TransactionType.RECEIVED, taka = "6000")
        )
        val invalid = CalculationEngine.validateTransaction(
            type = TransactionType.LENT,
            amountPoisha = 400_000L,
            existingPersonActiveTxs = active,
            editingTransactionId = 1L
        )
        assertTrue(invalid is CalculationEngine.ValidationResult.Invalid)
    }

    @Test
    fun `very large amounts compute cleanly without overflow`() {
        val txs = listOf(
            tx(1, type = TransactionType.LENT, taka = "9999999999.99"),
            tx(2, type = TransactionType.LENT, taka = "500000000.01")
        )
        val summary = CalculationEngine.calculateSummary(txs)
        assertEquals(1_050_000_000_000L, summary.totalLentPoisha)
        assertTrue(CalculationEngine.formatPoisha(summary.totalLentPoisha).startsWith("৳"))
    }

    @Test
    fun `calculator engine chained operations percent and divide by zero`() {
        val calc = CalculatorEngine()
        calc.onDigit("1"); calc.onDigit("0"); calc.onDigit("0"); calc.onDigit("0"); calc.onDigit("0")
        calc.onOperator("+")
        calc.onDigit("1"); calc.onDigit("5")
        calc.onPercent() // 15% of 10000 = 1500
        val res = calc.onEquals()
        assertEquals("11,500", res.display)

        calc.onClear()
        calc.onDigit("5"); calc.onOperator("÷"); calc.onDigit("0")
        val err = calc.onEquals()
        assertNotNull(err.error)
    }

    @Test
    fun `changing loan type during edit is blocked if repayments would exceed remaining loan`() {
        val active = listOf(
            tx(1, type = TransactionType.LENT, taka = "10000"),
            tx(2, type = TransactionType.RECEIVED, taka = "4000")
        )
        // Attempting to switch LENT #1 to BORROWED would leave received=4000 > lent=0
        val res = CalculationEngine.validateTransaction(
            type = TransactionType.BORROWED,
            amountPoisha = 1_000_000L,
            existingPersonActiveTxs = active,
            editingTransactionId = 1L
        )
        assertTrue(res is CalculationEngine.ValidationResult.Invalid)
    }

    @Test
    fun `scientific notation input is rejected cleanly`() {
        assertNull(CalculationEngine.parseTakaToPoisha("1e5"))
        assertNull(CalculationEngine.parseTakaToPoisha("NaN"))
        assertNull(CalculationEngine.parseTakaToPoisha("Infinity"))
    }
}
