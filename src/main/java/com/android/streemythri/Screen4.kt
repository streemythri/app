package com.android.streemythri

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class Contact(val name: String, val phone: String)

// ---------- Simple local storage (SharedPreferences + JSON) ----------
private const val PREFS = "guardian_prefs"
private const val KEY = "contacts"

fun loadContacts(context: Context): List<Contact> {
    val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY, null) ?: return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Contact(o.getString("name"), o.getString("phone"))
        }
    } catch (e: Exception) {
        emptyList()
    }
}

fun saveContacts(context: Context, list: List<Contact>) {
    val arr = JSONArray()
    list.forEach {
        arr.put(JSONObject().put("name", it.name).put("phone", it.phone))
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit().putString(KEY, arr.toString()).apply()
}

// ---------- Location + SMS helpers ----------
private fun hasLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

// Uses the last known fix if it is under 2 minutes old, otherwise asks for a fresh one.
// Always calls onResult exactly once (null if no location could be found within ~10 seconds).
@SuppressLint("MissingPermission")
private fun fetchLocation(context: Context, onResult: (Location?) -> Unit) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = lm.getProviders(true)

    val last = providers.mapNotNull {
        try {
            lm.getLastKnownLocation(it)
        } catch (e: SecurityException) {
            null
        }
    }.maxByOrNull { it.time }

    if (last != null && System.currentTimeMillis() - last.time < 2 * 60 * 1000) {
        onResult(last)
        return
    }

    val provider = when {
        providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> {
            onResult(last)
            return
        }
    }

    val handler = Handler(Looper.getMainLooper())
    var done = false
    val finish: (Location?) -> Unit = { loc ->
        if (!done) {
            done = true
            onResult(loc ?: last)
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val cancel = CancellationSignal()
        handler.postDelayed({
            cancel.cancel()
            finish(null)
        }, 10_000)
        lm.getCurrentLocation(provider, cancel, context.mainExecutor) { loc -> finish(loc) }
    } else {
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                finish(location)
            }
        }
        handler.postDelayed({
            lm.removeUpdates(listener)
            finish(null)
        }, 10_000)
        @Suppress("DEPRECATION")
        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
    }
}

// Opens the default messaging app with the number and message already filled in.
private fun openSms(context: Context, phone: String, location: Location?) {
    val body = if (location != null) {
        "My current location: https://maps.google.com/?q=${location.latitude},${location.longitude}\n" +
                "Current location sent by Stree Mythri"
    } else {
        "I could not get my exact location.\nSent by Stree Mythri"
    }
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}"))
        .putExtra("sms_body", body)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No messaging app found", Toast.LENGTH_SHORT).show()
    }
}

// ---------- Screen ----------
@Preview
@Composable
fun Screen4() {
    val context = LocalContext.current
    val contacts = remember { mutableStateListOf<Contact>().apply { addAll(loadContacts(context)) } }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    // Contact waiting for the location permission result
    var pendingContact by remember { mutableStateOf<Contact?>(null) }

    fun sendLocationSms(contact: Contact) {
        Toast.makeText(context, "Getting your location…", Toast.LENGTH_SHORT).show()
        fetchLocation(context) { loc -> openSms(context, contact.phone, loc) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val contact = pendingContact
        pendingContact = null
        if (contact != null) {
            if (result.values.any { it }) {
                sendLocationSms(contact)
            } else {
                // Permission denied: still open the SMS app so the person can write manually
                openSms(context, contact.phone, null)
            }
        }
    }

    // Colors for the input fields. The typed text color is 0xFFAA97B4.
    val inputTextColor = Color(0xFFAA97B4)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = inputTextColor,
        unfocusedTextColor = inputTextColor,
        focusedBorderColor = Color(0xFF7B2CBF),
        unfocusedBorderColor = Color(0xFF3A3A3A),
        focusedLabelColor = Color(0xFFC9B3E1),
        unfocusedLabelColor = Color(0xFFAA97B4),
        cursorColor = inputTextColor
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_img2),
            contentDescription = "Background Image",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillHeight
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10002B)),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("My Contacts", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = "Contact Name", color = Color(0xFFB8A7D3), fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { input -> phone = input.filter { it.isDigit() || it == '+' } },
                    label = { Text(text = "Phone Number", color = Color(0xFFB8A7D3), fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = {
                        when {
                            name.isBlank() ->
                                Toast.makeText(context, "Enter a name", Toast.LENGTH_SHORT).show()
                            phone.length < 3 ->
                                Toast.makeText(context, "Enter a valid phone number", Toast.LENGTH_SHORT).show()
                            else -> {
                                contacts.add(Contact(name.trim(), phone))
                                saveContacts(context, contacts)
                                name = ""
                                phone = ""
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF501847)),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Save Contact", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(Modifier.height(16.dp))

                Text("Saved Contacts", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                if (contacts.isEmpty()) {
                    Text("No contacts saved yet.", color = Color(0xFFAA97B4), fontSize = 14.sp)
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(contacts, key = { it.name + it.phone }) { contact ->
                        ContactRow(
                            contact = contact,
                            onCall = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.phone)}"))
                                context.startActivity(intent)
                            },
                            onMessage = {
                                if (hasLocationPermission(context)) {
                                    sendLocationSms(contact)
                                } else {
                                    pendingContact = contact
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            onDelete = {
                                contacts.remove(contact)
                                saveContacts(context, contacts)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContactRow(
    contact: Contact,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0A0A)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(contact.phone, color = Color(0xFFCCCCCC), fontSize = 13.sp)
            }
            IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, contentDescription = "Call", tint = Color(0xFF00C853))
            }
            IconButton(onClick = onMessage) {
                Icon(Icons.Default.Email, contentDescription = "Send location by message", tint = Color(0xFF7B2CBF))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
            }
        }
    }
}