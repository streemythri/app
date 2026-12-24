package com.android.streemythri

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GreenDot = Color(0xFF00E676)
private val RedDot = Color(0xFFFF5252)

@Composable
private fun StatusRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    dotColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = title,
            modifier = Modifier.size(35.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color(0xFFC9B3E1),
                fontWeight = FontWeight.W700,
                fontSize = 20.sp
            )
            Text(
                text = subtitle,
                color = Color(0xFFAA97B4),
                fontWeight = FontWeight.W700,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color = dotColor, shape = CircleShape)
        )
    }
}

@Preview
@Composable
fun Screen2(safetyOn: Boolean = true) {
    val sensorDot = if (safetyOn) GreenDot else RedDot

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_img2),
            contentDescription = "Background Image",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillHeight
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 15.dp)
        ) {
            // Scrollable so the SOS card is always reachable on small screens
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.safetymanage),
                        contentDescription = "Logo",
                        modifier = Modifier
                            .size(110.dp)
                            .padding(10.dp)
                    )
                }

                // Status heading
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            Text(
                                text = "Protection is ",
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF9ADAC4)
                            )
                            Text(
                                text = if (safetyOn) "ON" else "OFF",
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (safetyOn) Color(0xFF14AE14) else RedDot
                            )
                        }
                        Text(
                            text = if (safetyOn) "You are safe and monitored "
                            else "Turn on Safety Mode on the Home screen",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF9ADAC4)
                        )
                    }
                }

                // Sensor status card
                Card(
                    onClick = { },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF390769)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 12.dp,
                        pressedElevation = 20.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0xFF390769),
                            spotColor = Color(0xFF390769)
                        )
                ) {
                    StatusRow(
                        iconRes = R.drawable.s21,
                        title = "Motion Monitoring",
                        subtitle = "(Accelerometer + Gyroscope)",
                        dotColor = sensorDot
                    )
                    StatusRow(
                        iconRes = R.drawable.s22,
                        title = "Shake Detection",
                        subtitle = "(Intelligent Pattern)",
                        dotColor = sensorDot
                    )
                    StatusRow(
                        iconRes = R.drawable.s23,
                        title = "Location Services",
                        subtitle = "(Background Active)",
                        dotColor = GreenDot
                    )

                    val batteryLevel = rememberBatteryPercentage()
                    StatusRow(
                        iconRes = R.drawable.s24,
                        title = "Battery Level",
                        subtitle = "$batteryLevel%",
                        dotColor = if (batteryLevel > 20) GreenDot else RedDot
                    )
                }

                // SOS triggers card
                Card(
                    onClick = { },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF390769)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 12.dp,
                        pressedElevation = 20.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0xFF390769),
                            spotColor = Color(0xFF390769)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(45.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4B0554))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.waves),
                                contentDescription = "Safe",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(45.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SOS will be triggered if:",
                                color = Color(0xFFC9B3E1),
                                fontWeight = FontWeight.W700,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "• Suspicious movement detected",
                                color = Color(0xFFAA97B4),
                                fontWeight = FontWeight.W700,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "• Or manual activation",
                                color = Color(0xFFAA97B4),
                                fontWeight = FontWeight.W700,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}