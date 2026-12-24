package com.android.streemythri

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun RowScope.ActionTile(
    onClick: () -> Unit,
    containerColor: Color,
    textColor: Color,
    iconRes: Int,
    iconSize: Dp,
    description: String,
    lines: List<String>
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .height(110.dp)
            .shadow(
                elevation = 50.dp,
                shape = RoundedCornerShape(15.dp),
                ambientColor = Color.Black,
                spotColor = Color.Black
            ),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White
        )
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = description,
                modifier = Modifier.size(iconSize)
            )
            lines.forEach {
                Text(
                    text = it,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor
                )
            }
        }
    }
}

@Preview
@Composable
fun Screen1(
    onJourneyGuardian: () -> Unit = {},
    onGuardianCircle: () -> Unit = {},
    onSafety: () -> Unit = {},
    onEmergencyHelpline: () -> Unit = {},
    onSos: () -> Unit = {},
    safetyOn: Boolean = true,
    onSafetyChange: (Boolean) -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_img),
            contentDescription = "Background Image",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillHeight
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 15.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.stree_mythri),
                    contentDescription = "Logo",
                    modifier = Modifier.size(90.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row {
                        Text(
                            text = "STREE",
                            color = Color(0xFFE7176F),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "MYTHRI",
                            color = Color(0xFFFFFFFF),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Safety Beyond a Single Tap.",
                        color = Color(0xFFFFFFFF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // SOS button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = onSos,
                    modifier = Modifier
                        .size(200.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = Color.White,
                            spotColor = Color.Red
                        ),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFBD0404),
                        contentColor = Color.White
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.buzz),
                            contentDescription = "SOS",
                            modifier = Modifier.size(45.dp)
                        )
                        Text(
                            text = "SOS",
                            fontSize = 45.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap to Emergency Alert",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Safety Mode card (state is hoisted to BottomNavigation)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF390769)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.safetymanage),
                        contentDescription = "Safe",
                        modifier = Modifier.size(35.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Safety Mode",
                            color = Color.White,
                            fontWeight = FontWeight.W800
                        )
                        Text(
                            text = if (safetyOn) "Active" else "Not Active",
                            color = if (safetyOn) Color.Green else Color.Red,
                            fontWeight = FontWeight.W800
                        )
                    }
                    Switch(
                        checked = safetyOn,
                        onCheckedChange = onSafetyChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color.Green,
                            checkedBorderColor = Color(0xFF7B2CBF),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.Red,
                            uncheckedBorderColor = Color(0xFF7B2CBF)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            // Action tiles, row 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Journey Guardian -> Screen3
                ActionTile(
                    onClick = onJourneyGuardian,
                    containerColor = Color(0xFF2A026B),
                    textColor = Color(0xFFB8A7D3),
                    iconRes = R.drawable.pinre,
                    iconSize = 30.dp,
                    description = "Journey Guardian",
                    lines = listOf("Journey", "Guardian")
                )
                // Guardian Circle -> Screen4
                ActionTile(
                    onClick = onGuardianCircle,
                    containerColor = Color(0xFF501847),
                    textColor = Color(0xFFD0A6CB),
                    iconRes = R.drawable.groupre,
                    iconSize = 35.dp,
                    description = "Guardian Circle",
                    lines = listOf("Guardian", "Circle")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action tiles, row 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Safety -> Screen2
                ActionTile(
                    onClick = onSafety,
                    containerColor = Color(0xFF1E2961),
                    textColor = Color(0xFFA4ADDA),
                    iconRes = R.drawable.phone_callre,
                    iconSize = 35.dp,
                    description = "Safety",
                    lines = listOf("Safety")
                )
                // Emergency Helpline -> dial 112
                ActionTile(
                    onClick = onEmergencyHelpline,
                    containerColor = Color(0xFF1E4A3B),
                    textColor = Color(0xFF9ADAC4),
                    iconRes = R.drawable.emergency_callre,
                    iconSize = 35.dp,
                    description = "Emergency Helpline",
                    lines = listOf("Emergency", "Helpline")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}