package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.majek.hazmny.data.database.entities.MonthIncome
import java.time.LocalDate

/** One income source as a month sees it: the source's name and what it brought in. */
data class MonthIncomeRow(
    val incomeSourceId: Long,
    val name: String,
    val amount: Long,
    val isSalary: Boolean
)

@Dao
interface MonthIncomeDao {

    /**
     * A source he removed still shows in the months it brought money into: deleting it from
     * the list must not rewrite a month that already happened.
     */
    @Query(
        "SELECT i.income_source_id AS incomeSourceId, s.name AS name, i.amount AS amount, " +
            "s.is_salary AS isSalary " +
            "FROM MonthIncome i JOIN IncomeSource s ON s.id = i.income_source_id " +
            "WHERE i.month_id = :monthId " +
            "ORDER BY s.is_salary DESC, s.sort_order, s.id"
    )
    suspend fun getRowsForMonth(monthId: Long): List<MonthIncomeRow>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM MonthIncome WHERE month_id = :monthId")
    suspend fun getTotalForMonth(monthId: Long): Long

    @Query("SELECT amount FROM MonthIncome WHERE month_id = :monthId AND income_source_id = :sourceId")
    suspend fun getAmount(monthId: Long, sourceId: Long): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: MonthIncome): Long

    @Query(
        "UPDATE MonthIncome SET amount = :amount, updated_at = :now " +
            "WHERE month_id = :monthId AND income_source_id = :sourceId"
    )
    suspend fun updateAmount(monthId: Long, sourceId: Long, amount: Long, now: LocalDate)

    /**
     * Every row, including the ones hidden from the screens, for the backup file: a copy
     * that leaves out a deleted row would restore a different app than the one he had.
     */
    @Query("SELECT * FROM MonthIncome")
    suspend fun getAllForBackup(): List<MonthIncome>
}
