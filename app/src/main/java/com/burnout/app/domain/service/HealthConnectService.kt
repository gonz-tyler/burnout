package com.burnout.app.domain.service

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.burnout.app.data.local.entity.BodyMeasurement
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectService @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val permissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
    )

    fun isSdkAvailable(): Boolean {
        val status = HealthConnectClient.getSdkStatus(context)
        return status == HealthConnectClient.SDK_AVAILABLE
    }

    private fun getClient(): HealthConnectClient? {
        return if (isSdkAvailable()) HealthConnectClient.getOrCreate(context) else null
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = getClient() ?: return false
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    suspend fun readMeasurements(
        startTime: Instant = Instant.now().minusSeconds(180 * 86400L),
        endTime: Instant = Instant.now()
    ): List<BodyMeasurement> {
        val client = getClient() ?: return emptyList()
        if (!hasAllPermissions()) return emptyList()

        val timeRangeFilter = TimeRangeFilter.between(startTime, endTime)

        val weightResponse = runCatching {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = timeRangeFilter
                )
            )
        }.getOrNull()

        val bodyFatResponse = runCatching {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = BodyFatRecord::class,
                    timeRangeFilter = timeRangeFilter
                )
            )
        }.getOrNull()

        val zone = ZoneId.systemDefault()
        // Map epoch day to measurements
        val dayMap = mutableMapOf<Long, BodyMeasurement>()

        weightResponse?.records?.forEach { record ->
            val epochDay = record.time.atZone(zone).toLocalDate().toEpochDay()
            val epochMillis = record.time.toEpochMilli()
            val existing = dayMap[epochDay]
            val newMeasurement = existing?.copy(
                weightKg = record.weight.inKilograms,
                healthConnectId = record.metadata.id
            ) ?: BodyMeasurement(
                id = UUID.randomUUID().toString(),
                date = epochMillis,
                weightKg = record.weight.inKilograms,
                source = "HEALTH_CONNECT",
                healthConnectId = record.metadata.id
            )
            dayMap[epochDay] = newMeasurement
        }

        bodyFatResponse?.records?.forEach { record ->
            val epochDay = record.time.atZone(zone).toLocalDate().toEpochDay()
            val epochMillis = record.time.toEpochMilli()
            val existing = dayMap[epochDay]
            val newMeasurement = existing?.copy(
                bodyFatPercentage = record.percentage.value,
                healthConnectId = existing.healthConnectId ?: record.metadata.id
            ) ?: BodyMeasurement(
                id = UUID.randomUUID().toString(),
                date = epochMillis,
                bodyFatPercentage = record.percentage.value,
                source = "HEALTH_CONNECT",
                healthConnectId = record.metadata.id
            )
            dayMap[epochDay] = newMeasurement
        }

        return dayMap.values.sortedBy { it.date }
    }
}
