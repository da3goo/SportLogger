package com.sporttracker.app.core.database.converters

import androidx.room.TypeConverter
import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.ScheduleType
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WeeklyPreset

class DatabaseConverters {

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType = ScheduleType.valueOf(value)

    @TypeConverter
    fun fromWeeklyPreset(value: WeeklyPreset?): String? = value?.name

    @TypeConverter
    fun toWeeklyPreset(value: String?): WeeklyPreset? = value?.let(WeeklyPreset::valueOf)

    @TypeConverter
    fun fromDurationUnit(value: DurationUnit): String = value.name

    @TypeConverter
    fun toDurationUnit(value: String): DurationUnit = DurationUnit.valueOf(value)

    @TypeConverter
    fun fromExerciseType(value: ExerciseType): String = value.name

    @TypeConverter
    fun toExerciseType(value: String): ExerciseType = ExerciseType.valueOf(value)

    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus = SessionStatus.valueOf(value)
}
