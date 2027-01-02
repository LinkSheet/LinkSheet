package app.linksheet.feature.engine.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import app.linksheet.api.database.BaseDao
import app.linksheet.api.database.UserDataDao
import app.linksheet.feature.engine.database.entity.ExpressionRule
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpressionRuleDao : BaseDao<ExpressionRule>, UserDataDao {
    @Query("SELECT * FROM ${ExpressionRule.TABLE_NAME}")
    override fun getAll(): Flow<List<ExpressionRule>>

    @Query("DELETE FROM ${ExpressionRule.TABLE_NAME}")
    override suspend fun deleteAll()

    @Query("SELECT * FROM ${ExpressionRule.TABLE_NAME} WHERE id = :id")
    suspend fun getById(id: Long): ExpressionRule?

    @Update
    suspend fun update(rule: ExpressionRule)

    @Query("UPDATE ${ExpressionRule.TABLE_NAME} SET position = :position WHERE id = :id")
    suspend fun updatePosition(id: Long, position: Int)

    @Transaction
    suspend fun updatePositions(positions: Map<Long, Int>) {
        for ([id, position] in positions) {
            updatePosition(id, position)
        }
    }

    @Query("DELETE FROM ${ExpressionRule.TABLE_NAME} WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: Collection<Long>)
}
