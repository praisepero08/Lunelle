package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.CervicalMucusType
import com.example.domain.FlowLevel
import com.example.domain.MoodType
import com.example.domain.SymptomType

class LunelleConverters {
  @TypeConverter
  fun fromFlowLevel(value: FlowLevel): String = value.name

  @TypeConverter
  fun toFlowLevel(value: String): FlowLevel =
    FlowLevel.entries.firstOrNull { it.name == value } ?: FlowLevel.NONE

  @TypeConverter
  fun fromCervicalMucus(value: CervicalMucusType): String = value.name

  @TypeConverter
  fun toCervicalMucus(value: String): CervicalMucusType =
    CervicalMucusType.entries.firstOrNull { it.name == value } ?: CervicalMucusType.NONE

  @TypeConverter
  fun fromMoodList(list: List<MoodType>): String = list.joinToString(",") { it.name }

  @TypeConverter
  fun toMoodList(raw: String): List<MoodType> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",").mapNotNull { token -> MoodType.entries.firstOrNull { it.name == token } }
  }

  @TypeConverter
  fun fromSymptomList(list: List<SymptomType>): String = list.joinToString(",") { it.name }

  @TypeConverter
  fun toSymptomList(raw: String): List<SymptomType> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",").mapNotNull { token ->
      SymptomType.entries.firstOrNull { it.name == token }
    }
  }
}
