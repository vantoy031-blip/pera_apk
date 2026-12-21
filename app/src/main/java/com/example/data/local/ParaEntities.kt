package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType(
    val labelBn: String,
    val labelEn: String,
    val shortBn: String
) {
    LENT("টাকা ধার দিলাম", "Money Lent", "ধার দিয়েছি"),
    BORROWED("টাকা ধার নিলাম", "Money Borrowed", "ধার নিয়েছি"),
    RECEIVED("টাকা ফেরত পেলাম", "Money Received", "ফেরত পেয়েছি"),
    REPAID("টাকা ফেরত দিলাম", "Money Repaid", "ফেরত দিয়েছি")
}

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val phoneNumber: String = "",
    val photoUri: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["personId"]),
        Index(value = ["timestamp"]),
        Index(value = ["type"]),
        Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personId: Long,
    val type: String, // TransactionType.name
    val amountPoisha: Long, // Always integer poisha (1 Taka = 100 Poisha)
    val timestamp: Long,
    val dueDate: Long? = null,
    val note: String = "",
    val attachmentUri: String = "",
    val isReversed: Boolean = false,
    val reversedAt: Long? = null,
    val isDemo: Boolean = false,
    val idempotencyKey: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val txType: TransactionType
        get() = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.LENT)
}

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val action: String, // CREATED, EDITED, REVERSED, RESTORED, PERSON_ADDED, PERSON_EDITED, BACKUP_RESTORED, DEMO_LOADED, DEMO_CLEARED
    val entityType: String, // TRANSACTION, PERSON, SYSTEM
    val entityId: Long,
    val summary: String,
    val beforeAmountPoisha: Long? = null,
    val afterAmountPoisha: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["personId"]), Index(value = ["dueDate"])]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personId: Long,
    val transactionId: Long? = null,
    val title: String,
    val message: String,
    val amountPoisha: Long,
    val dueDate: Long,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "debt_card_history",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["personId"]), Index(value = ["createdAt"])]
)
data class DebtCardHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personId: Long,
    val personName: String,
    val templateId: String,
    val templateLabelBn: String,
    val headline: String,
    val customMessage: String,
    val mascotMood: String,
    val bgThemeId: String,
    val glassStyleId: String,
    val aspectMode: String, // PORTRAIT_1080_1350, SQUARE_1080_1080
    val exportFormat: String, // PNG, PDF, SHARE_PNG, SHARE_PDF
    val showPhone: Boolean = false,
    val showNotes: Boolean = false,
    val showDueDate: Boolean = true,
    val snapshotRemainingPoisha: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
