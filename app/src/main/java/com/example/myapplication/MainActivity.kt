package com.example.mobileassignment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.*
import android.location.*
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import kotlin.math.sqrt

class MainActivity : ComponentActivity(), SensorEventListener {

    // 📍 Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var onlineLocation: Location? = null
    private var offlineLocation: Location? = null

    // 🛰 Satellites
    private val gps = mutableStateOf(0)
    private val glonass = mutableStateOf(0)
    private val beidou = mutableStateOf(0)

    // 📍 UI Text
    private val onlineText = mutableStateOf("No data")
    private val offlineText = mutableStateOf("No data")
    private val comparisonText = mutableStateOf("No comparison yet")

    // 📱 Accelerometer
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private val x = mutableStateOf(0f)
    private val y = mutableStateOf(0f)
    private val z = mutableStateOf(0f)
    private val force = mutableStateOf(0f)
    private val activityState = mutableStateOf("Idle")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {

            Scaffold(containerColor = Color(0xFF2B0A66)) {

                val scroll = rememberScrollState()

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    // 📍 GPS SECTION
                    Text("📍 GPS SYSTEM", color = Color.White)

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Online Location")
                            Text(onlineText.value)
                        }
                    }

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Offline Location")
                            Text(offlineText.value)
                        }
                    }

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Comparison")
                            Text(comparisonText.value)
                        }
                    }

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Satellites")
                            Text("GPS: ${gps.value}")
                            Text("GLONASS: ${glonass.value}")
                            Text("BeiDou: ${beidou.value}")
                        }
                    }

                    Button(onClick = { startLocation() }) {
                        Text("Start GPS")
                    }

                    Spacer(Modifier.height(20.dp))

                    // 📱 ACCELEROMETER SECTION
                    Text("📱 ACCELEROMETER", color = Color.White)

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("X: ${x.value}")
                            Text("Y: ${y.value}")
                            Text("Z: ${z.value}")
                            Text("Force: ${force.value}")
                        }
                    }

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Activity Detection")
                            Text(activityState.value)
                        }
                    }

                    Card {
                        Column(Modifier.padding(12.dp)) {
                            Text("Accelerometer Specs")
                            Text("Type: High-G Accelerometer")
                            Text("Range: ±16g")
                            Text("Use Case: Accident Detection")
                        }
                    }
                }
            }
        }

        startSensors()
    }

    // 📍 GPS
    private fun startLocation() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        // Online
        fusedLocationClient.lastLocation.addOnSuccessListener {
            onlineLocation = it
            onlineText.value = "Lat: ${it?.latitude}\nLng: ${it?.longitude}"
        }

        // Offline
        fusedLocationClient.lastLocation.addOnSuccessListener {
            offlineLocation = it
            offlineText.value = "Lat: ${it?.latitude}\nLng: ${it?.longitude}"
        }

        compare()

        startSatellites()
    }

    private fun compare() {
        val onAcc = onlineLocation?.accuracy ?: return
        val offAcc = offlineLocation?.accuracy ?: return

        comparisonText.value =
            if (onAcc < offAcc) "Online more accurate"
            else "Offline more stable"
    }

    // 🛰 Satellites
    private fun startSatellites() {

        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        manager.registerGnssStatusCallback(object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {

                var g = 0
                var gl = 0
                var b = 0

                for (i in 0 until status.satelliteCount) {
                    when (status.getConstellationType(i)) {
                        GnssStatus.CONSTELLATION_GPS -> g++
                        GnssStatus.CONSTELLATION_GLONASS -> gl++
                        GnssStatus.CONSTELLATION_BEIDOU -> b++
                    }
                }

                gps.value = g
                glonass.value = gl
                beidou.value = b
            }
        })
    }

    // 📱 Sensor
    private fun startSensors() {

        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {

        val xV = event.values[0]
        val yV = event.values[1]
        val zV = event.values[2]

        x.value = xV
        y.value = yV
        z.value = zV

        val total = sqrt(xV * xV + yV * yV + zV * zV)
        force.value = total

        activityState.value = when {
            total < 1.5 -> "Idle"
            total < 3 -> "Walking"
            else -> "Moving / Impact"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}