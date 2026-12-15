package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.CervicalMucusType
import com.example.domain.FlowLevel
import com.example.domain.MoodType
import com.example.domain.SymptomType

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
  @PrimaryKey val dateEpochDay: Long,
  val flow: FlowLevel = FlowLevel.NONE,
  val moods: List<MoodType> = emptyList(),
  val symptoms: List<SymptomType> = emptyList(),
  val cervicalMucus: CervicalMucusType = CervicalMucusType.NONE,
  val bbtCelsius: Double? = null,
  val sleepHours: Double? = null,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  fun hasAnyContent(): Boolean {
    return flow != FlowLevel.NONE ||
      moods.isNotEmpty() ||
      symptoms.isNotEmpty() ||
      cervicalMucus != CervicalMucusType.NONE ||
      bbtCelsius != null ||
      sleepHours != null ||
      notes.isNotBlank()
  }
}

@Entity(tableName = "cycle_periods")
data class CyclePeriodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val startEpochDay: Long,
  val endEpochDay: Long? = null,
  val isUserConfirmed: Boolean = true,
)
