package com.example.expensetracker.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// Таблицы

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val color: Long,
    val type: TransactionType
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId"), Index("dateEpochDay")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val type: TransactionType,
    val categoryId: Long,
    val note: String,
    val dateEpochDay: Long
)

data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: CategoryEntity
)

// Запросы

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id")
    suspend fun usageCount(id: Long): Int

    @Upsert
    suspend fun upsert(entity: CategoryEntity)

    @Insert
    suspend fun insertAll(entities: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TransactionDao {
    @androidx.room.Transaction
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionWithCategory>>

    @androidx.room.Transaction
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionWithCategory?

    @Upsert
    suspend fun upsert(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)
}

// База

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "expenses.db").build()
    }
}

// Стартовые категории

object DefaultCategories {
    val all: List<Category> = listOf(
        Category(name = "Продукты", iconKey = "food", color = 0xFF66BB6A, type = TransactionType.EXPENSE),
        Category(name = "Транспорт", iconKey = "transport", color = 0xFF42A5F5, type = TransactionType.EXPENSE),
        Category(name = "Жильё", iconKey = "home", color = 0xFFAB47BC, type = TransactionType.EXPENSE),
        Category(name = "Покупки", iconKey = "shopping", color = 0xFFFFA726, type = TransactionType.EXPENSE),
        Category(name = "Здоровье", iconKey = "health", color = 0xFFEF5350, type = TransactionType.EXPENSE),
        Category(name = "Развлечения", iconKey = "fun", color = 0xFFEC407A, type = TransactionType.EXPENSE),
        Category(name = "Образование", iconKey = "education", color = 0xFF26A69A, type = TransactionType.EXPENSE),
        Category(name = "Другое", iconKey = "other", color = 0xFF8D6E63, type = TransactionType.EXPENSE),
        Category(name = "Зарплата", iconKey = "salary", color = 0xFF2E7D32, type = TransactionType.INCOME),
        Category(name = "Подарки", iconKey = "gift", color = 0xFFFF7043, type = TransactionType.INCOME),
        Category(name = "Другой доход", iconKey = "other", color = 0xFF78909C, type = TransactionType.INCOME)
    )
}

// Преобразование «БД ↔ модель приложения»

fun CategoryEntity.toDomain() = Category(id, name, iconKey, color, type)

fun Category.toEntity() = CategoryEntity(id, name, iconKey, color, type)

fun TransactionWithCategory.toDomain() = Transaction(
    id = transaction.id,
    amountMinor = transaction.amountMinor,
    type = transaction.type,
    category = category.toDomain(),
    note = transaction.note,
    date = LocalDate.ofEpochDay(transaction.dateEpochDay)
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    amountMinor = amountMinor,
    type = type,
    categoryId = category.id,
    note = note,
    dateEpochDay = date.toEpochDay()
)