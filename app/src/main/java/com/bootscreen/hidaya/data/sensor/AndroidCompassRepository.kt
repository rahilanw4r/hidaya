package com.bootscreen.hidaya.data.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.bootscreen.hidaya.domain.QiblaCalculator
import com.bootscreen.hidaya.domain.model.CompassAccuracy
import com.bootscreen.hidaya.domain.model.CompassReading
import com.bootscreen.hidaya.domain.repository.CompassRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Streams smoothed true-north azimuth readings using [Sensor.TYPE_ROTATION_VECTOR]
 * (with accelerometer + magnetometer fallback) and [GeomagneticField] declination correction.
 */
@Singleton
class AndroidCompassRepository @Inject constructor(
    @ApplicationContext context: Context,
) : CompassRepository {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    override fun isCompassSensorAvailable(): Boolean {
        val hasMagnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
        val hasRotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
        val hasAccelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        return hasMagnetometer && (hasRotationVector || hasAccelerometer)
    }

    override fun observeCompass(
        latitude: Double?,
        longitude: Double?,
        altitudeMeters: Double?,
    ): Flow<CompassReading> = callbackFlow {
        val magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (magnetometerSensor == null || (rotationVectorSensor == null && accelerometerSensor == null)) {
            trySend(
                CompassReading(
                    azimuthDegrees = 0.0,
                    accuracy = CompassAccuracy.UNAVAILABLE,
                    hasMagnetometer = false,
                ),
            )
            awaitClose {}
            return@callbackFlow
        }

        val declinationDegrees = if (latitude != null && longitude != null) {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                (altitudeMeters ?: 0.0).toFloat(),
                System.currentTimeMillis(),
            ).declination.toDouble()
        } else {
            0.0
        }

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val lastAccel = FloatArray(3)
        val lastMagnet = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false
        var smoothedAzimuth: Double? = null
        var currentAccuracy = CompassAccuracy.MEDIUM

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val magneticAzimuth = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        QiblaCalculator.normalizeAngle(Math.toDegrees(orientationAngles[0].toDouble()))
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, lastAccel, 0, 3)
                        hasAccel = true
                        if (!hasMagnet) return
                        if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMagnet)) {
                            return
                        }
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        QiblaCalculator.normalizeAngle(Math.toDegrees(orientationAngles[0].toDouble()))
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, lastMagnet, 0, 3)
                        hasMagnet = true
                        if (!hasAccel) return
                        if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMagnet)) {
                            return
                        }
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        QiblaCalculator.normalizeAngle(Math.toDegrees(orientationAngles[0].toDouble()))
                    }

                    else -> return
                }

                val trueAzimuth = QiblaCalculator.normalizeAngle(magneticAzimuth + declinationDegrees)
                val nextAzimuth = smoothedAzimuth?.let { prev ->
                    QiblaCalculator.smoothAngleDegrees(
                        previousDegrees = prev,
                        targetDegrees = trueAzimuth,
                        alpha = SMOOTHING_ALPHA,
                    )
                } ?: trueAzimuth
                smoothedAzimuth = nextAzimuth

                trySend(
                    CompassReading(
                        azimuthDegrees = nextAzimuth,
                        accuracy = currentAccuracy,
                        hasMagnetometer = true,
                    ),
                )
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    currentAccuracy = accuracy.toCompassAccuracy()
                }
            }
        }

        if (rotationVectorSensor != null) {
            val accuracyOnlyListener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) = Unit
                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    currentAccuracy = accuracy.toCompassAccuracy()
                }
            }
            sensorManager.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(accuracyOnlyListener, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose {
                sensorManager.unregisterListener(listener)
                sensorManager.unregisterListener(accuracyOnlyListener)
            }
        } else {
            sensorManager.registerListener(listener, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    private fun Int.toCompassAccuracy(): CompassAccuracy = when (this) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
        else -> CompassAccuracy.UNRELIABLE
    }

    private companion object {
        const val SMOOTHING_ALPHA = 0.18f
    }
}
