package com.sporttracker.app.feature.settings.data.serialization

import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.ScheduleType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

class BackupJsonCodec @Inject constructor() {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(envelope: FullBackupEnvelope): String =
        json.encodeToString(FullBackupEnvelope.serializer(), envelope)

    fun decodeAndValidate(jsonText: String): FullBackupEnvelope {
        val rootElement = try {
            json.parseToJsonElement(jsonText)
        } catch (e: SerializationException) {
            throw BackupJsonException.InvalidJsonFormat(e)
        }

        val rootObject = rootElement as? JsonObject
            ?: throw BackupJsonException.InvalidJsonFormat(null)

        val versionElement = rootObject["schemaVersion"]
            ?: throw BackupJsonException.InvalidBackupData(
                "В файле отсутствует обязательное поле schemaVersion.",
            )
        val version = versionElement.jsonPrimitive.intOrNull
            ?: throw BackupJsonException.InvalidBackupData(
                "Поле schemaVersion должно быть целым числом.",
            )
        if (version < 1 || version > CURRENT_SCHEMA_VERSION) {
            throw BackupJsonException.UnsupportedSchemaVersion(
                foundVersion = version,
                maxSupported = CURRENT_SCHEMA_VERSION,
            )
        }

        val fileType = rootObject["fileType"]?.jsonPrimitive?.content
        if (fileType != FullBackupEnvelope.FILE_TYPE_FULL_BACKUP) {
            throw BackupJsonException.InvalidBackupData(
                "Этот файл не является полным бэкапом (fileType=${fileType ?: "отсутствует"}). " +
                    "Для импорта одной программы используйте «Импорт программы».",
            )
        }

        val envelope = try {
            json.decodeFromJsonElement(FullBackupEnvelope.serializer(), rootElement)
        } catch (e: SerializationException) {
            throw BackupJsonException.InvalidJsonFormat(e)
        }

        return validateEnvelope(envelope)
    }

    private fun validateEnvelope(envelope: FullBackupEnvelope): FullBackupEnvelope {
        envelope.exercises.forEach { ex ->
            if (ex.name.trim().isEmpty()) {
                throw BackupJsonException.InvalidBackupData("В справочнике есть упражнение без названия.")
            }
        }

        val exerciseIds = envelope.exercises.map { it.id }.toSet()

        envelope.programs.forEach { program ->
            if (program.name.trim().isEmpty()) {
                throw BackupJsonException.InvalidBackupData("В бэкапе есть программа без названия.")
            }
            if (program.durationUnit != DurationUnit.UNSPECIFIED && program.durationValue <= 0) {
                throw BackupJsonException.InvalidBackupData(
                    "Некорректная длительность программы «${program.name}».",
                )
            }
            if (program.scheduleType == ScheduleType.WEEKLY_THREE && program.weeklyPreset == null) {
                throw BackupJsonException.InvalidBackupData(
                    "Для программы «${program.name}» не указано расписание дней недели.",
                )
            }
            program.plans.forEach { plan ->
                if (plan.name.trim().isEmpty()) {
                    throw BackupJsonException.InvalidBackupData(
                        "В программе «${program.name}» есть план без названия.",
                    )
                }
                plan.exercises.forEach { planEx ->
                    if (planEx.exerciseId !in exerciseIds) {
                        throw BackupJsonException.InvalidBackupData(
                            "В плане «${plan.name}» ссылка на отсутствующее упражнение id=${planEx.exerciseId}.",
                        )
                    }
                    if (planEx.targetSets !in 1..5) {
                        throw BackupJsonException.InvalidBackupData(
                            "Некорректное число подходов (${planEx.targetSets}) в плане «${plan.name}».",
                        )
                    }
                    if (planEx.restSeconds < 0) {
                        throw BackupJsonException.InvalidBackupData(
                            "Отрицательный отдых в плане «${plan.name}».",
                        )
                    }
                    if (planEx.exerciseType == ExerciseType.TIMER &&
                        planEx.targetDurationSeconds != null &&
                        planEx.targetDurationSeconds <= 0
                    ) {
                        throw BackupJsonException.InvalidBackupData(
                            "Некорректная длительность таймера в плане «${plan.name}».",
                        )
                    }
                }
            }
        }

        return envelope
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}
