package com.android.streemythri

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

data class PoliceStation(val name: String, val position: LatLng, val distanceM: Float)

data class PlaceResult(val name: String, val position: LatLng)

private const val ARRIVAL_RADIUS_M = 50f

@Composable
fun Screen3(sosTrigger: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    var myLocation by remember { mutableStateOf<LatLng?>(null) }
    var station by remember { mutableStateOf<PoliceStation?>(null) }
    var status by remember { mutableStateOf("") }

    // Destination / journey state
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceResult>>(emptyList()) }
    var destination by remember { mutableStateOf<LatLng?>(null) }
    var destName by remember { mutableStateOf("") }
    var tracking by remember { mutableStateOf(false) }
    var trail by remember { mutableStateOf<List<LatLng>>(emptyList()) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(12.9716, 77.5946), 12f)
    }

    // Ask for permission when the screen opens
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    // Center on the user once permission is available
    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            currentLatLng(context)?.let {
                myLocation = it
                cameraState.animate(CameraUpdateFactory.newLatLngZoom(it, 15f))
            }
        }
    }

    // SOS flow: find nearest police station, THEN open dialer with 112
    LaunchedEffect(sosTrigger) {
        if (sosTrigger > 0) {
            status = "SOS activated. Finding nearest police station..."
            withTimeoutOrNull(6000L) {
                if (hasPermission) {
                    val here = currentLatLng(context)
                    if (here != null) {
                        myLocation = here
                        val found = findNearestPolice(here)
                        if (found != null) {
                            station = found
                            status = "Nearest: ${found.name} (${found.distanceM.toInt()} m)"
                            cameraState.animate(CameraUpdateFactory.newLatLngZoom(found.position, 15f))
                            delay(1200) // let the user see the result briefly
                        }
                    }
                }
            }
            if (station == null) status = "Could not find a station. Opening dialer..."
            dialEmergency(context)
        }
    }

    // Live location updates while a journey is active
    DisposableEffect(tracking, hasPermission) {
        if (tracking && hasPermission) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
                .setMinUpdateDistanceMeters(5f)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let {
                        val p = LatLng(it.latitude, it.longitude)
                        myLocation = p
                        trail = trail + p
                    }
                }
            }
            try {
                @SuppressLint("MissingPermission")
                client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (e: SecurityException) {
                // permission was revoked
            }
            onDispose { client.removeLocationUpdates(callback) }
        } else {
            onDispose { }
        }
    }

    // Follow the user while tracking, and detect arrival
    LaunchedEffect(myLocation) {
        val me = myLocation
        val dest = destination
        if (tracking && me != null) {
            cameraState.animate(CameraUpdateFactory.newLatLng(me))
            if (dest != null && distanceBetween(me, dest) < ARRIVAL_RADIUS_M) {
                tracking = false
                status = "You have arrived at $destName."
                shareText(
                    context,
                    "I have reached $destName safely.\n" +
                            "My location: ${mapsLink(me)}"
                )
            }
        }
    }

    val doSearch: () -> Unit = {
        focusManager.clearFocus()
        if (query.isNotBlank()) {
            scope.launch {
                status = "Searching..."
                val found = searchPlaces(query.trim(), myLocation)
                results = found
                status = if (found.isEmpty()) "No places found. Try another name or long-press the map." else ""
            }
        }
    }

    val startJourney: () -> Unit = {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else if (destination != null) {
            scope.launch {
                status = "Getting your location..."
                val here = myLocation ?: currentLatLng(context)
                if (here == null) {
                    status = "Could not get your location. Turn on GPS and try again."
                } else {
                    myLocation = here
                    trail = listOf(here)
                    tracking = true
                    status = "Journey started to $destName"
                    shareText(
                        context,
                        "I'm travelling to $destName. Follow my location:\n" +
                                "${mapsLink(here)}\n" +
                                "Destination: ${mapsLink(destination!!)}"
                    )
                }
            }
        }
    }

    val me = myLocation
    val dest = destination
    val remainingM = if (me != null && dest != null) distanceBetween(me, dest) else null

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = MapProperties(isMyLocationEnabled = hasPermission),
            uiSettings = MapUiSettings(myLocationButtonEnabled = hasPermission),
            onMapLongClick = { point ->
                if (!tracking) {
                    destination = point
                    destName = "Dropped pin"
                    results = emptyList()
                    status = "Destination set. Tap Start Journey."
                }
            }
        ) {
            station?.let {
                Marker(
                    state = MarkerState(position = it.position),
                    title = it.name,
                    snippet = "Police station",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )
            }
            destination?.let {
                Marker(
                    state = MarkerState(position = it),
                    title = destName.ifEmpty { "Destination" },
                    snippet = "Destination"
                )
            }
            if (trail.size > 1) {
                Polyline(
                    points = trail,
                    color = Color(0xFF7B2CBF),
                    width = 12f
                )
            }
        }

        // Top: search + results + status
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            if (!tracking) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search destination") },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { doSearch() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (results.isNotEmpty() && !tracking) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    results.forEach { place ->
                        Text(
                            text = place.name,
                            color = Color.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    destination = place.position
                                    destName = place.name.split(",").take(2).joinToString(",").trim()
                                    results = emptyList()
                                    status = "Destination set. Tap Start Journey."
                                    scope.launch {
                                        cameraState.animate(
                                            CameraUpdateFactory.newLatLngZoom(place.position, 15f)
                                        )
                                    }
                                }
                                .padding(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            val headline = when {
                tracking && remainingM != null ->
                    "Heading to $destName: ${formatDistance(remainingM)} left"
                status.isNotEmpty() -> status
                else -> "Journey Guardian"
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF390769))
            ) {
                Text(
                    text = headline,
                    color = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (tracking) {
                Row(horizontalArrangement = Arrangement.Center) {
                    Button(
                        onClick = {
                            val here = myLocation
                            if (here != null) {
                                shareText(
                                    context,
                                    "Update: on my way to $destName.\n" +
                                            "My location now: ${mapsLink(here)}"
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B2CBF))
                    ) {
                        Text("Share update", color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            tracking = false
                            trail = emptyList()
                            destination = null
                            destName = ""
                            status = "Journey stopped."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBD0404))
                    ) {
                        Text("Stop journey", color = Color.White)
                    }
                }
            } else {
                if (destination != null) {
                    Button(
                        onClick = startJourney,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E4A3B))
                    ) {
                        Text("Start Journey & share live location", color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Button(
                    onClick = {
                        if (!hasPermission) {
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        } else {
                            scope.launch {
                                status = "Searching nearest police station..."
                                val here = currentLatLng(context)
                                val found = here?.let { findNearestPolice(it) }
                                if (found != null) {
                                    station = found
                                    status = "Nearest: ${found.name} (${found.distanceM.toInt()} m)"
                                    cameraState.animate(
                                        CameraUpdateFactory.newLatLngZoom(found.position, 15f)
                                    )
                                } else {
                                    status = "No police station found nearby."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B2CBF))
                ) {
                    Text("Find nearest police station", color = Color.White)
                }
            }
        }
    }
}

private fun distanceBetween(a: LatLng, b: LatLng): Float {
    val res = FloatArray(1)
    Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, res)
    return res[0]
}

private fun formatDistance(m: Float): String =
    if (m >= 1000f) String.format("%.1f km", m / 1000f) else "${m.toInt()} m"

private fun mapsLink(p: LatLng): String =
    "https://maps.google.com/?q=${p.latitude},${p.longitude}"

// Opens the share sheet (WhatsApp, SMS, etc.) with the given text
private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, "Share live location")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}

@SuppressLint("MissingPermission")
private suspend fun currentLatLng(context: Context): LatLng? =
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (cont.isActive) cont.resume(loc?.let { LatLng(it.latitude, it.longitude) })
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }

// Place search using OpenStreetMap Nominatim (no API key needed)
private suspend fun searchPlaces(text: String, near: LatLng?): List<PlaceResult> =
    withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder("https://nominatim.openstreetmap.org/search?format=json&limit=5")
            sb.append("&q=").append(URLEncoder.encode(text, "UTF-8"))
            if (near != null) {
                // Prefer results around the user (about 50 km box)
                val d = 0.5
                sb.append("&viewbox=")
                    .append(near.longitude - d).append(",")
                    .append(near.latitude + d).append(",")
                    .append(near.longitude + d).append(",")
                    .append(near.latitude - d)
            }
            val conn = (URL(sb.toString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "StreeMythri/1.0 (Android safety app)")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val arr = JSONArray(body)
            val list = mutableListOf<PlaceResult>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    PlaceResult(
                        name = o.optString("display_name", "Unnamed place"),
                        position = LatLng(o.getDouble("lat"), o.getDouble("lon"))
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

// Uses OpenStreetMap's Overpass API (no API key needed)
private suspend fun findNearestPolice(origin: LatLng, radiusM: Int = 5000): PoliceStation? =
    withContext(Dispatchers.IO) {
        try {
            val query = "[out:json][timeout:5];(" +
                    "node(around:$radiusM,${origin.latitude},${origin.longitude})[amenity=police];" +
                    "way(around:$radiusM,${origin.latitude},${origin.longitude})[amenity=police];" +
                    ");out center 30;"
            val url = URL("https://overpass-api.de/api/interpreter?data=" +
                    URLEncoder.encode(query, "UTF-8"))
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 5000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val elements = JSONObject(body).getJSONArray("elements")
            var best: PoliceStation? = null
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val lat: Double
                val lon: Double
                if (el.has("lat")) {
                    lat = el.getDouble("lat"); lon = el.getDouble("lon")
                } else if (el.has("center")) {
                    val c = el.getJSONObject("center")
                    lat = c.getDouble("lat"); lon = c.getDouble("lon")
                } else continue

                val res = FloatArray(1)
                Location.distanceBetween(origin.latitude, origin.longitude, lat, lon, res)
                val name = el.optJSONObject("tags")?.optString("name").orEmpty()
                    .ifEmpty { "Police Station" }
                if (best == null || res[0] < best.distanceM) {
                    best = PoliceStation(name, LatLng(lat, lon), res[0])
                }
            }
            best
        } catch (e: Exception) {
            null
        }
    }