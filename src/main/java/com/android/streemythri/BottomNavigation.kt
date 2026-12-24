package com.android.streemythri

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.android.streemythri.ui.theme.StreeMythriTheme

data class NavItem(
    val label: String,
    val image: Int
)

@Composable
fun BottomNavigation(modifier: Modifier = Modifier) {

    var selectedIndex by remember { mutableIntStateOf(0) }

    // Incremented every time SOS fires (button or shake); Screen3 reacts to it
    var sosTrigger by remember { mutableIntStateOf(0) }

    // Safety Mode lives here so it survives tab switches and controls the shake service
    var safetyOn by remember { mutableStateOf(true) }

    val context = LocalContext.current

    val triggerSos: () -> Unit = {
        selectedIndex = 2   // go to Journey tab
        sosTrigger++        // Screen3: find nearest police station, then dial 112
    }

    // Start / stop the background shake service with Safety Mode
    LaunchedEffect(safetyOn) {
        if (safetyOn) ShakeService.start(context) else ShakeService.stop(context)
    }

    // React to a shake detected by the background service
    val pending by SosBus.pendingSos.collectAsState()
    LaunchedEffect(pending) {
        if (pending) {
            SosBus.pendingSos.value = false   // consume
            triggerSos()
        }
    }

    val navItems = listOf(
        NavItem("Home", R.drawable.home),
        NavItem("Safety", R.drawable.safety),
        NavItem("Journey", R.drawable.pin),
        NavItem("Guardian", R.drawable.group)
    )

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF10002B)
            ) {

                navItems.forEachIndexed { index, item ->

                    NavigationBarItem(
                        selected = selectedIndex == index,

                        onClick = {
                            selectedIndex = index
                        },

                        label = {
                            Text(item.label)
                        },

                        icon = {
                            Image(
                                painter = painterResource(id = item.image),
                                contentDescription = item.label,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = Color(0xFF7B2CBF),
                            indicatorColor = Color(0xFF390769),
                            unselectedTextColor = Color(0xFF7B2CBF)
                        )
                    )
                }
            }
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedIndex) {

                0 -> {
                    Screen1(
                        onJourneyGuardian = { selectedIndex = 2 },
                        onGuardianCircle = { selectedIndex = 3 },
                        onSafety = { selectedIndex = 1 },
                        onEmergencyHelpline = { dialEmergency(context) },
                        onSos = triggerSos,
                        safetyOn = safetyOn,
                        onSafetyChange = { safetyOn = it }
                    )
                }
                1 -> {
                    Screen2(safetyOn = safetyOn)
                }
                2 -> {
                    Screen3(sosTrigger = sosTrigger)
                }
                3 -> {
                    Screen4()
                }
            }
        }
    }
}

// Opens the dial pad with 112 filled in (no CALL_PHONE permission needed)
fun dialEmergency(context: Context) {
    val intent = Intent(Intent.ACTION_DIAL, "tel:112".toUri())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BottomNavigationPreview() {
    StreeMythriTheme {
        BottomNavigation()
    }
}