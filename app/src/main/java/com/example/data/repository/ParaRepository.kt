package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AuditLogEntity
import com.example.data.local.ParaDatabase
import com.example.data.local.PersonEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.CalculationEngine
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class RepoResult<out T> {
    data class Success<T>(val value: T) : RepoResult<T>()
    data class Error(val messageBn: String) : RepoResult<Nothing>()
}

class ParaRepository(private val db: ParaDatabase) {
    private val personDao = db.personDao()
    private val txDao = db.transactionDao()
    private val auditDao = db.auditLogDao()
    private val reminderDao = db.reminderDao()
    private val cardHistoryDao = db.debtCardHistoryDao()

    val people: Flow<List<PersonEntity>> = personDao.observeAllPeople()
    val transactions: Flow<List<TransactionEntity>> = txDao.observeAllTransactions()
    val auditLogs: Flow<List<AuditLogEntity>> = auditDao.observeRecentLogs()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val cardHistory: Flow<List<com.example.data.local.DebtCardHistoryEntity>> = cardHistoryDao.observeAllCards()

    suspend fun addPerson(
        fullName: String,
        phone: String,
        photoUri: String,
        notes: String
    ): RepoResult<Long> {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty()) return RepoResult.Error("মানুষের নাম লেখা বাধ্যতামূলক!")
        val id = db.withTransaction {
            val newId = personDao.insertPerson(
                PersonEntity(
                    fullName = cleanName,
                    phoneNumber = phone.trim(),
                    photoUri = photoUri.trim(),
                    notes = notes.trim()
                )
            )
            auditDao.insertLog(
                AuditLogEntity(
                    action = "PERSON_ADDED",
                    entityType = "PERSON",
                    entityId = newId,
                    summary = "নতুন ব্যক্তি যোগ: $cleanName"
                )
            )
            newId
        }
        return RepoResult.Success(id)
    }

    suspend fun updatePerson(person: PersonEntity): RepoResult<Unit> {
        if (person.fullName.isBlank()) return RepoResult.Error("মানুষের নাম ফাঁকা রাখা যাবে না!")
        db.withTransaction {
            personDao.updatePerson(person.copy(fullName = person.fullName.trim()))
            auditDao.insertLog(
                AuditLogEntity(
                    action = "PERSON_EDITED",
                    entityType = "PERSON",
                    entityId = person.id,
                    summary = "প্রোফাইল আপডেট: ${person.fullName.trim()}"
                )
            )
        }
        return RepoResult.Success(Unit)
    }

    suspend fun addTransaction(
        personId: Long,
        type: TransactionType,
        amountPoisha: Long,
        timestamp: Long,
        dueDate: Long?,
        note: String,
        attachmentUri: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): RepoResult<Long> {
        return try {
            val resultId = db.withTransaction {
                if (txDao.countByIdempotencyKey(idempotencyKey) > 0) {
                    throw IllegalStateException("ডুপ্লিকেট লেনদেন আটকানো হয়েছে!")
                }
                val person = personDao.getPersonById(personId)
                    ?: throw IllegalStateException("ব্যক্তি খুঁজে পাওয়া যায়নি!")
                val existingActive = txDao.getActiveTransactionsForPersonOnce(personId)
                val validation = CalculationEngine.validateTransaction(
                    type = type,
                    amountPoisha = amountPoisha,
                    existingPersonActiveTxs = existingActive
                )
                if (validation is CalculationEngine.ValidationResult.Invalid) {
                    throw IllegalArgumentException(validation.messageBn)
                }

                val txId = txDao.insertTransaction(
                    TransactionEntity(
                        personId = personId,
                        type = type.name,
                        amountPoisha = amountPoisha,
                        timestamp = timestamp,
                        dueDate = dueDate,
                        note = note.trim(),
                        attachmentUri = attachmentUri.trim(),
                        idempotencyKey = idempotencyKey
                    )
                )

                auditDao.insertLog(
                    AuditLogEntity(
                        action = "CREATED",
                        entityType = "TRANSACTION",
                        entityId = txId,
                        summary = "${person.fullName} — ${type.shortBn} (${CalculationEngine.formatPoisha(amountPoisha)})",
                        afterAmountPoisha = amountPoisha
                    )
                )

                if (dueDate != null && (type == TransactionType.LENT || type == TransactionType.BORROWED)) {
                    val funnyMsg = if (type == TransactionType.LENT) {
                        "ভাই, ${person.fullName}-এর কাছ থেকে টাকা ফেরতের দিন চলে এসেছে!"
                    } else {
                        "আজকে ${person.fullName}-কে ধার শোধ করে একটা প্যারা কমানোর দিন!"
                    }
                    reminderDao.insertReminder(
                        ReminderEntity(
                            personId = personId,
                            transactionId = txId,
                            title = if (type == TransactionType.LENT) "পাওনা আদায়: ${person.fullName}" else "দেনা পরিশোধ: ${person.fullName}",
                            message = funnyMsg,
                            amountPoisha = amountPoisha,
                            dueDate = dueDate
                        )
                    )
                }
                txId
            }
            RepoResult.Success(resultId)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "লেনদেন সংরক্ষণ করতে সমস্যা হয়েছে!")
        }
    }

    suspend fun updateTransaction(
        existing: TransactionEntity,
        newType: TransactionType,
        newAmountPoisha: Long,
        newTimestamp: Long,
        newDueDate: Long?,
        newNote: String,
        newAttachmentUri: String
    ): RepoResult<Unit> {
        return try {
            db.withTransaction {
                val active = txDao.getActiveTransactionsForPersonOnce(existing.personId)
                val validation = CalculationEngine.validateTransaction(
                    type = newType,
                    amountPoisha = newAmountPoisha,
                    existingPersonActiveTxs = active,
                    editingTransactionId = existing.id
                )
                if (validation is CalculationEngine.ValidationResult.Invalid) {
                    throw IllegalArgumentException(validation.messageBn)
                }
                val updated = existing.copy(
                    type = newType.name,
                    amountPoisha = newAmountPoisha,
                    timestamp = newTimestamp,
                    dueDate = newDueDate,
                    note = newNote.trim(),
                    attachmentUri = newAttachmentUri.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                txDao.updateTransaction(updated)
                val personName = personDao.getPersonById(existing.personId)?.fullName ?: "Unknown"
                auditDao.insertLog(
                    AuditLogEntity(
                        action = "EDITED",
                        entityType = "TRANSACTION",
                        entityId = existing.id,
                        summary = "$personName — লেনদেন সম্পাদনা (${CalculationEngine.formatPoisha(existing.amountPoisha)} → ${CalculationEngine.formatPoisha(newAmountPoisha)})",
                        beforeAmountPoisha = existing.amountPoisha,
                        afterAmountPoisha = newAmountPoisha
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "আপডেট করতে সমস্যা হয়েছে!")
        }
    }

    /**
     * Soft reversal preserves complete audit history instead of silently erasing financial records.
     */
    suspend fun reverseTransaction(tx: TransactionEntity): RepoResult<Unit> {
        return try {
            db.withTransaction {
                if (tx.isReversed) return@withTransaction
                // Ensure reversing a loan won't leave orphan repayments exceeding remaining loans
                val otherActive = txDao.getActiveTransactionsForPersonOnce(tx.personId).filter { it.id != tx.id }
                val newSummary = CalculationEngine.calculateSummary(otherActive)
                if (newSummary.totalReceivablePoisha < 0L) {
                    throw IllegalStateException("এই ধার বাতিল করলে ফেরত পাওয়া টাকা পাওনার চেয়ে বেশি হয়ে যাবে! আগে ফেরত এন্ট্রিটি বাতিল করুন।")
                }
                if (newSummary.totalPayablePoisha < 0L) {
                    throw IllegalStateException("এই ধার বাতিল করলে পরিশোধিত টাকা দেনার চেয়ে বেশি হয়ে যাবে! আগে পরিশোধ এন্ট্রিটি বাতিল করুন।")
                }

                txDao.updateTransaction(
                    tx.copy(
                        isReversed = true,
                        reversedAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                reminderDao.deleteRemindersByTransaction(tx.id)
                val personName = personDao.getPersonById(tx.personId)?.fullName ?: "Unknown"
                auditDao.insertLog(
                    AuditLogEntity(
                        action = "REVERSED",
                        entityType = "TRANSACTION",
                        entityId = tx.id,
                        summary = "$personName — ${tx.txType.shortBn} (${CalculationEngine.formatPoisha(tx.amountPoisha)}) বাতিল",
                        beforeAmountPoisha = tx.amountPoisha,
                        afterAmountPoisha = 0L
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "লেনদেন বাতিল করা যায়নি!")
        }
    }

    suspend fun restoreTransaction(tx: TransactionEntity): RepoResult<Unit> {
        return try {
            db.withTransaction {
                val active = txDao.getActiveTransactionsForPersonOnce(tx.personId)
                val check = CalculationEngine.validateTransaction(tx.txType, tx.amountPoisha, active, tx.id)
                if (check is CalculationEngine.ValidationResult.Invalid) {
                    throw IllegalArgumentException(check.messageBn)
                }
                txDao.updateTransaction(tx.copy(isReversed = false, reversedAt = null, updatedAt = System.currentTimeMillis()))
                val personName = personDao.getPersonById(tx.personId)?.fullName ?: "Unknown"
                auditDao.insertLog(
                    AuditLogEntity(
                        action = "RESTORED",
                        entityType = "TRANSACTION",
                        entityId = tx.id,
                        summary = "$personName — ${tx.txType.shortBn} (${CalculationEngine.formatPoisha(tx.amountPoisha)}) পুনরুদ্ধার",
                        afterAmountPoisha = tx.amountPoisha
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "পুনরুদ্ধার করা যায়নি!")
        }
    }

    suspend fun addReminder(
        personId: Long,
        title: String,
        message: String,
        amountPoisha: Long,
        dueDate: Long
    ): RepoResult<Long> {
        val id = reminderDao.insertReminder(
            ReminderEntity(
                personId = personId,
                title = title.trim().ifEmpty { "টাকা ফেরতের রিমাইন্ডার" },
                message = message.trim().ifEmpty { "ভাই, টাকা ফেরতের দিন চলে এসেছে!" },
                amountPoisha = amountPoisha.coerceAtLeast(0L),
                dueDate = dueDate
            )
        )
        return RepoResult.Success(id)
    }

    suspend fun toggleReminderComplete(reminder: ReminderEntity) {
        val done = !reminder.isCompleted
        reminderDao.updateReminder(
            reminder.copy(
                isCompleted = done,
                completedAt = if (done) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.deleteReminderById(id)
    }

    // --- Snapshot & Restore for JSON Backup ---

    suspend fun getAllPeopleOnce(): List<PersonEntity> = personDao.getAllPeopleOnce()
    suspend fun getAllTransactionsOnce(): List<TransactionEntity> = txDao.getAllTransactionsOnce()
    suspend fun getAllAuditLogsOnce(): List<AuditLogEntity> = auditDao.getAllLogsOnce()
    suspend fun getAllRemindersOnce(): List<ReminderEntity> = reminderDao.getAllRemindersOnce()

    suspend fun replaceAllData(
        people: List<PersonEntity>,
        transactions: List<TransactionEntity>,
        reminders: List<ReminderEntity>,
        auditLogs: List<AuditLogEntity>
    ) {
        db.withTransaction {
            reminderDao.deleteAllReminders()
            txDao.deleteAllTransactions()
            personDao.deleteAllPeople()
            auditDao.deleteAllLogs()

            if (people.isNotEmpty()) personDao.insertPeople(people)
            if (transactions.isNotEmpty()) txDao.insertTransactions(transactions)
            if (reminders.isNotEmpty()) reminderDao.insertReminders(reminders)
            if (auditLogs.isNotEmpty()) auditDao.insertLogs(auditLogs)

            auditDao.insertLog(
                AuditLogEntity(
                    action = "BACKUP_RESTORED",
                    entityType = "SYSTEM",
                    entityId = 0L,
                    summary = "ব্যাকআপ রিস্টোর সফল (${people.size} ব্যক্তি, ${transactions.size} লেনদেন)"
                )
            )
        }
    }

    suspend fun clearAllData() {
        db.withTransaction {
            cardHistoryDao.deleteAllCards()
            reminderDao.deleteAllReminders()
            txDao.deleteAllTransactions()
            personDao.deleteAllPeople()
            auditDao.deleteAllLogs()
        }
    }

    suspend fun saveCardHistory(entry: com.example.data.local.DebtCardHistoryEntity): Long {
        return cardHistoryDao.insertCard(entry)
    }

    suspend fun deleteCardHistory(id: Long) {
        cardHistoryDao.deleteCardById(id)
    }

    /**
     * Optional explicitly marked Demo Mode loader (clearly tagged with isDemo=true).
     */
    suspend fun loadDemoData() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        db.withTransaction {
            // Avoid duplicating demo rows
            txDao.deleteDemoTransactions()
            personDao.deleteDemoPeople()

            val rahimId = personDao.insertPerson(
                PersonEntity(fullName = "Rahim (Demo)", phoneNumber = "01711-000111", notes = "অফিসের বন্ধু", isDemo = true, createdAt = now - 25 * day)
            )
            val karimId = personDao.insertPerson(
                PersonEntity(fullName = "Karim (Demo)", phoneNumber = "01812-000222", notes = "রুমমেট", isDemo = true, createdAt = now - 20 * day)
            )
            val nusratId = personDao.insertPerson(
                PersonEntity(fullName = "Nusrat (Demo)", phoneNumber = "01913-000333", notes = "কাজিন", isDemo = true, createdAt = now - 12 * day)
            )

            val tx1 = txDao.insertTransaction(
                TransactionEntity(
                    personId = rahimId, type = TransactionType.LENT.name, amountPoisha = 1_000_000L, // ৳10,000
                    timestamp = now - 18 * day, dueDate = now + 4 * day, note = "জরুরি বাসা ভাড়া সাহায্য",
                    isDemo = true, idempotencyKey = "demo_tx_1_${UUID.randomUUID()}"
                )
            )
            txDao.insertTransaction(
                TransactionEntity(
                    personId = rahimId, type = TransactionType.RECEIVED.name, amountPoisha = 300_000L, // ৳3,000
                    timestamp = now - 8 * day, note = "প্রথম কিস্তি ফেরত",
                    isDemo = true, idempotencyKey = "demo_tx_2_${UUID.randomUUID()}"
                )
            )
            val tx3 = txDao.insertTransaction(
                TransactionEntity(
                    personId = karimId, type = TransactionType.BORROWED.name, amountPoisha = 800_000L, // ৳8,000
                    timestamp = now - 14 * day, dueDate = now - 1 * day, note = "ফোন মেরামতের জন্য ধার",
                    isDemo = true, idempotencyKey = "demo_tx_3_${UUID.randomUUID()}"
                )
            )
            txDao.insertTransaction(
                TransactionEntity(
                    personId = karimId, type = TransactionType.REPAID.name, amountPoisha = 200_000L, // ৳2,000
                    timestamp = now - 5 * day, note = "আংশিক পরিশোধ",
                    isDemo = true, idempotencyKey = "demo_tx_4_${UUID.randomUUID()}"
                )
            )
            txDao.insertTransaction(
                TransactionEntity(
                    personId = nusratId, type = TransactionType.LENT.name, amountPoisha = 450_000L, // ৳4,500
                    timestamp = now - 4 * day, note = "বই কেনা ও ট্যুর",
                    isDemo = true, idempotencyKey = "demo_tx_5_${UUID.randomUUID()}"
                )
            )
            txDao.insertTransaction(
                TransactionEntity(
                    personId = nusratId, type = TransactionType.RECEIVED.name, amountPoisha = 450_000L, // ৳4,500 settled
                    timestamp = now - 1 * day, note = "পুরোপুরি সেটেল!",
                    isDemo = true, idempotencyKey = "demo_tx_6_${UUID.randomUUID()}"
                )
            )

            reminderDao.insertReminder(
                ReminderEntity(
                    personId = rahimId, transactionId = tx1, title = "পাওনা আদায়: Rahim (Demo)",
                    message = "ভাই, টাকা ফেরতের দিন চলে এসেছে!", amountPoisha = 700_000L, dueDate = now + 4 * day
                )
            )
            reminderDao.insertReminder(
                ReminderEntity(
                    personId = karimId, transactionId = tx3, title = "দেনা পরিশোধ: Karim (Demo)",
                    message = "আজকে একটা প্যারা কমানোর দিন!", amountPoisha = 600_000L, dueDate = now - 1 * day
                )
            )

            auditDao.insertLog(
                AuditLogEntity(
                    action = "DEMO_LOADED", entityType = "SYSTEM", entityId = 0L,
                    summary = "ডেমো ডাটা লোড করা হয়েছে (বাস্তব হিসাব থেকে আলাদা)"
                )
            )
        }
    }

    suspend fun clearDemoData() {
        db.withTransaction {
            val demoPeopleIds = personDao.getAllPeopleOnce().filter { it.isDemo }.map { it.id }.toSet()
            if (demoPeopleIds.isNotEmpty()) {
                txDao.deleteDemoTransactions()
                personDao.deleteDemoPeople()
                auditDao.insertLog(
                    AuditLogEntity(
                        action = "DEMO_CLEARED", entityType = "SYSTEM", entityId = 0L,
                        summary = "ডেমো ডাটা মুছে ফেলা হয়েছে"
                    )
                )
            }
        }
    }
}
