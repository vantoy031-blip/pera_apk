package com.example.domain

import com.example.data.local.PersonEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Single Source of Truth deterministic financial calculation engine.
 * - Uses integer smallest currency unit (Poisha: 1 BDT = 100 Poisha) for all stored ledger amounts.
 * - Uses BigDecimal (DECIMAL128) & BigInteger internally to avoid floating-point errors and overflow.
 * - Never returns NaN or Infinity.
 */
object CalculationEngine {
    const val POISHA_PER_TAKA = 100L
    private val BD_HUNDRED = BigDecimal(100)
    private val CALC_CONTEXT = MathContext.DECIMAL128

    // --- Parsing & Formatting ---

    /**
     * Parses a user-entered Taka string (supports Bengali digits ০-৯ and commas) into integer poisha.
     * Returns null if invalid, negative, NaN, Infinity, or more than 2 decimal places after rounding.
     */
    fun parseTakaToPoisha(raw: String): Long? {
        val normalized = normalizeDigits(raw)
            .replace(",", "")
            .replace("৳", "")
            .replace("BDT", "", ignoreCase = true)
            .trim()
        if (normalized.isEmpty()) return null
        if (normalized.contains('e', ignoreCase = true)) return null
        return runCatching {
            val bd = BigDecimal(normalized)
            if (bd.compareTo(BigDecimal.ZERO) < 0) return null
            val poishaBd = bd.multiply(BD_HUNDRED).setScale(0, RoundingMode.HALF_UP)
            if (poishaBd.compareTo(BigDecimal(Long.MAX_VALUE)) > 0) return null
            poishaBd.longValueExact()
        }.getOrNull()
    }

    /**
     * Converts Bengali numerals (০-৯) to ASCII numerals (0-9).
     */
    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '০'..'৯') {
                sb.append(('0'.code + (ch.code - '০'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Formats integer poisha to exact Taka string without floating-point errors.
     * Example: 1000000L -> "৳10,000", 1000050L -> "৳10,000.50"
     */
    fun formatPoisha(
        poisha: Long,
        symbol: String = "৳",
        showDecimalsAlways: Boolean = false,
        showSign: Boolean = false
    ): String {
        val bi = BigInteger.valueOf(poisha)
        val negative = bi.signum() < 0
        val absBi = bi.abs()
        val hundred = BigInteger.valueOf(POISHA_PER_TAKA)
        val takaPart = absBi.divide(hundred)
        val remPoisha = absBi.remainder(hundred).toInt()

        val formattedTaka = formatBangladeshiGrouping(takaPart.toString())
        val prefix = when {
            negative -> "-$symbol"
            showSign && bi.signum() > 0 -> "+$symbol"
            else -> symbol
        }
        return if (remPoisha == 0 && !showDecimalsAlways) {
            "$prefix$formattedTaka"
        } else {
            "$prefix$formattedTaka.${remPoisha.toString().padStart(2, '0')}"
        }
    }

    /**
     * Formats raw Taka input string cleanly without losing precision.
     */
    fun formatPlainPoisha(poisha: Long): String {
        val bd = BigDecimal(poisha).divide(BD_HUNDRED, 2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (bd.scale() <= 0) bd.toPlainString() else bd.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    /**
     * Standard Bangladeshi / South Asian comma grouping: 12345678 -> 1,23,45,678
     */
    private fun formatBangladeshiGrouping(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    // --- Core Exact Arithmetic (used by Calculator & Tests) ---

    fun add(a: BigDecimal, b: BigDecimal): BigDecimal = a.add(b, CALC_CONTEXT)

    fun subtract(a: BigDecimal, b: BigDecimal): BigDecimal = a.subtract(b, CALC_CONTEXT)

    fun multiply(a: BigDecimal, b: BigDecimal): BigDecimal = a.multiply(b, CALC_CONTEXT)

    /**
     * Safe division that returns null on division by zero (never NaN/Infinity).
     */
    fun divide(a: BigDecimal, b: BigDecimal): BigDecimal? {
        if (b.compareTo(BigDecimal.ZERO) == 0) return null
        return runCatching { a.divide(b, 10, RoundingMode.HALF_UP).stripTrailingZeros() }.getOrNull()
    }

    /**
     * Computes `percent`% of `base`. Example: percentageOf(15, 10000) == 1500
     */
    fun percentageOf(percent: BigDecimal, base: BigDecimal): BigDecimal {
        return base.multiply(percent, CALC_CONTEXT)
            .divide(BD_HUNDRED, 10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
    }

    /**
     * Evaluates a safe percentage ratio: (part / whole) * 100 rounded to 1 decimal place.
     * Handles zero/negative denominators safely without NaN or Infinity.
     */
    fun safePercentage(partPoisha: Long, wholePoisha: Long): Double {
        if (wholePoisha <= 0L) return 0.0
        val ratio = BigDecimal(partPoisha)
            .multiply(BD_HUNDRED, CALC_CONTEXT)
            .divide(BigDecimal(wholePoisha), 1, RoundingMode.HALF_UP)
        val value = ratio.toDouble()
        return if (value.isFinite()) value else 0.0
    }

    fun formatPercent(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        val df = DecimalFormat("0.#", DecimalFormatSymbols(Locale.US))
        return "${df.format(safe)}%"
    }

    fun formatDecimal(bd: BigDecimal): String {
        val clean = if (bd.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else bd.stripTrailingZeros()
        val plain = clean.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val isNeg = intPart.startsWith("-")
        val digitsOnly = if (isNeg) intPart.substring(1) else intPart
        val grouped = formatBangladeshiGrouping(digitsOnly)
        val sign = if (isNeg) "-" else ""
        return if (parts.size > 1 && parts[1].isNotEmpty()) {
            "$sign$grouped.${parts[1]}"
        } else {
            "$sign$grouped"
        }
    }

    // --- Ledger Financial Summaries (Single Source of Truth) ---

    data class FinancialSummary(
        val totalLentPoisha: Long = 0L,
        val totalBorrowedPoisha: Long = 0L,
        val totalReceivedPoisha: Long = 0L,
        val totalRepaidPoisha: Long = 0L,
        val totalReceivablePoisha: Long = 0L, // Sum of valid LENT - Sum of valid RECEIVED
        val totalPayablePoisha: Long = 0L,    // Sum of valid BORROWED - Sum of valid REPAID
        val netBalancePoisha: Long = 0L,      // totalReceivable - totalPayable
        val receivableRepaidPercent: Double = 0.0,
        val receivableRemainingPercent: Double = 0.0,
        val payableRepaidPercent: Double = 0.0,
        val payableRemainingPercent: Double = 0.0,
        val activeTransactionCount: Int = 0
    )

    data class PersonBalanceSummary(
        val person: PersonEntity,
        val totalLentPoisha: Long,
        val totalBorrowedPoisha: Long,
        val totalReceivedPoisha: Long,
        val totalRepaidPoisha: Long,
        val receivableRemainingPoisha: Long, // >= 0
        val payableRemainingPoisha: Long,    // >= 0
        val netBalancePoisha: Long,          // receivableRemaining - payableRemaining
        val transactionCount: Int,
        val lastTransactionTime: Long?
    ) {
        val isSettled: Boolean
            get() = receivableRemainingPoisha == 0L && payableRemainingPoisha == 0L && transactionCount > 0
    }

    /**
     * Computes exact summary from valid (non-reversed) transactions using BigInteger sums.
     */
    fun calculateSummary(transactions: List<TransactionEntity>): FinancialSummary {
        var lent = BigInteger.ZERO
        var borrowed = BigInteger.ZERO
        var received = BigInteger.ZERO
        var repaid = BigInteger.ZERO
        var activeCount = 0

        for (tx in transactions) {
            if (tx.isReversed) continue
            activeCount++
            val amt = BigInteger.valueOf(tx.amountPoisha.coerceAtLeast(0L))
            when (tx.txType) {
                TransactionType.LENT -> lent = lent.add(amt)
                TransactionType.BORROWED -> borrowed = borrowed.add(amt)
                TransactionType.RECEIVED -> received = received.add(amt)
                TransactionType.REPAID -> repaid = repaid.add(amt)
            }
        }

        val lentL = lent.toSafeLong()
        val borrowedL = borrowed.toSafeLong()
        val receivedL = received.toSafeLong()
        val repaidL = repaid.toSafeLong()

        val receivableL = lent.subtract(received).toSafeLong()
        val payableL = borrowed.subtract(repaid).toSafeLong()
        val netL = lent.subtract(received).subtract(borrowed.subtract(repaid)).toSafeLong()

        val recRemaining = receivableL.coerceAtLeast(0L)
        val payRemaining = payableL.coerceAtLeast(0L)

        return FinancialSummary(
            totalLentPoisha = lentL,
            totalBorrowedPoisha = borrowedL,
            totalReceivedPoisha = receivedL,
            totalRepaidPoisha = repaidL,
            totalReceivablePoisha = receivableL,
            totalPayablePoisha = payableL,
            netBalancePoisha = netL,
            receivableRepaidPercent = safePercentage(receivedL, lentL),
            receivableRemainingPercent = if (lentL > 0L) safePercentage(recRemaining, lentL) else 0.0,
            payableRepaidPercent = safePercentage(repaidL, borrowedL),
            payableRemainingPercent = if (borrowedL > 0L) safePercentage(payRemaining, borrowedL) else 0.0,
            activeTransactionCount = activeCount
        )
    }

    /**
     * Calculates per-person balance cleanly from the same single source of truth.
     */
    fun calculatePersonSummary(
        person: PersonEntity,
        allTransactions: List<TransactionEntity>
    ): PersonBalanceSummary {
        val personTxs = allTransactions.filter { it.personId == person.id && !it.isReversed }
        val summary = calculateSummary(personTxs)
        return PersonBalanceSummary(
            person = person,
            totalLentPoisha = summary.totalLentPoisha,
            totalBorrowedPoisha = summary.totalBorrowedPoisha,
            totalReceivedPoisha = summary.totalReceivedPoisha,
            totalRepaidPoisha = summary.totalRepaidPoisha,
            receivableRemainingPoisha = summary.totalReceivablePoisha.coerceAtLeast(0L),
            payableRemainingPoisha = summary.totalPayablePoisha.coerceAtLeast(0L),
            netBalancePoisha = summary.netBalancePoisha,
            transactionCount = personTxs.size,
            lastTransactionTime = personTxs.maxOfOrNull { it.timestamp }
        )
    }

    fun calculateAllPeopleSummaries(
        people: List<PersonEntity>,
        allTransactions: List<TransactionEntity>
    ): List<PersonBalanceSummary> {
        val grouped = allTransactions.filter { !it.isReversed }.groupBy { it.personId }
        return people.map { person ->
            val txs = grouped[person.id].orEmpty()
            val summary = calculateSummary(txs)
            PersonBalanceSummary(
                person = person,
                totalLentPoisha = summary.totalLentPoisha,
                totalBorrowedPoisha = summary.totalBorrowedPoisha,
                totalReceivedPoisha = summary.totalReceivedPoisha,
                totalRepaidPoisha = summary.totalRepaidPoisha,
                receivableRemainingPoisha = summary.totalReceivablePoisha.coerceAtLeast(0L),
                payableRemainingPoisha = summary.totalPayablePoisha.coerceAtLeast(0L),
                netBalancePoisha = summary.netBalancePoisha,
                transactionCount = txs.size,
                lastTransactionTime = txs.maxOfOrNull { it.timestamp }
            )
        }
    }

    // --- Validation Rules ---

    sealed class ValidationResult {
        data object Valid : ValidationResult()
        data class Invalid(val messageBn: String) : ValidationResult()
    }

    /**
     * Validates a new or edited transaction strictly before writing to the database.
     * Ensures repayments never exceed the outstanding balance for that person.
     */
    fun validateTransaction(
        type: TransactionType,
        amountPoisha: Long?,
        existingPersonActiveTxs: List<TransactionEntity>,
        editingTransactionId: Long? = null
    ): ValidationResult {
        if (amountPoisha == null) {
            return ValidationResult.Invalid("সঠিক টাকার পরিমাণ লিখুন!")
        }
        if (amountPoisha <= 0L) {
            return ValidationResult.Invalid("টাকার পরিমাণ অবশ্যই ০ এর বেশি হতে হবে!")
        }
        val filtered = existingPersonActiveTxs.filter { it.id != editingTransactionId && !it.isReversed }
        val summary = calculateSummary(filtered)
        val amtBi = BigInteger.valueOf(amountPoisha)

        // When editing an existing transaction, ensure the resulting ledger NEVER leaves
        // totalReceived > totalLent or totalRepaid > totalBorrowed — even if changing transaction type!
        if (editingTransactionId != null) {
            val otherLent = filtered.sumTypeBi(TransactionType.LENT)
            val otherBorrowed = filtered.sumTypeBi(TransactionType.BORROWED)
            val otherReceived = filtered.sumTypeBi(TransactionType.RECEIVED)
            val otherRepaid = filtered.sumTypeBi(TransactionType.REPAID)

            val newLent = if (type == TransactionType.LENT) otherLent.add(amtBi) else otherLent
            val newBorrowed = if (type == TransactionType.BORROWED) otherBorrowed.add(amtBi) else otherBorrowed
            val newReceived = if (type == TransactionType.RECEIVED) otherReceived.add(amtBi) else otherReceived
            val newRepaid = if (type == TransactionType.REPAID) otherRepaid.add(amtBi) else otherRepaid

            if (newReceived > newLent) {
                return ValidationResult.Invalid("ইতিমধ্যে ফেরত পাওয়া টাকার চেয়ে ধার কম করা বা ধরন বদলানো যাবে না!")
            }
            if (newRepaid > newBorrowed) {
                return ValidationResult.Invalid("ইতিমধ্যে পরিশোধিত টাকার চেয়ে ধার কম করা বা ধরন বদলানো যাবে না!")
            }
        }

        return when (type) {
            TransactionType.LENT, TransactionType.BORROWED -> ValidationResult.Valid
            TransactionType.RECEIVED -> {
                val maxReceivable = summary.totalReceivablePoisha.coerceAtLeast(0L)
                if (maxReceivable == 0L) {
                    ValidationResult.Invalid("এই ব্যক্তির কাছে কোনো পাওনা বাকি নেই! নতুন ধার হিসেবে এন্ট্রি দিন।")
                } else if (amountPoisha > maxReceivable) {
                    ValidationResult.Invalid("বাকি পাওনা ${formatPoisha(maxReceivable)}! এর বেশি ফেরত নেওয়া যাবে না।")
                } else {
                    ValidationResult.Valid
                }
            }
            TransactionType.REPAID -> {
                val maxPayable = summary.totalPayablePoisha.coerceAtLeast(0L)
                if (maxPayable == 0L) {
                    ValidationResult.Invalid("এই ব্যক্তিকে কোনো দেনা বাকি নেই! নতুন ধার দেওয়া হিসেবে এন্ট্রি দিন।")
                } else if (amountPoisha > maxPayable) {
                    ValidationResult.Invalid("বাকি দেনা ${formatPoisha(maxPayable)}! এর বেশি পরিশোধ করা যাবে না।")
                } else {
                    ValidationResult.Valid
                }
            }
        }
    }

    private fun List<TransactionEntity>.sumTypeBi(type: TransactionType): BigInteger {
        var s = BigInteger.ZERO
        for (t in this) {
            if (!t.isReversed && t.txType == type) {
                s = s.add(BigInteger.valueOf(t.amountPoisha.coerceAtLeast(0L)))
            }
        }
        return s
    }

    private fun BigInteger.toSafeLong(): Long {
        val max = BigInteger.valueOf(Long.MAX_VALUE)
        val min = BigInteger.valueOf(Long.MIN_VALUE)
        return when {
            this > max -> Long.MAX_VALUE
            this < min -> Long.MIN_VALUE
            else -> this.toLong()
        }
    }
}
