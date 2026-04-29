package com.example.soilparinaam

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.*

// ─── Warm White Theme ───────────────────────────────────────────
val WarmBg = Color(0xFFFDF6EC)
val WarmCard = Color(0xFFFFFFFF)
val WarmGreen = Color(0xFF4CAF7D)
val WarmRed = Color(0xFFE05C5C)
val WarmYellow = Color(0xFFF5A623)
val WarmBrown = Color(0xFF8B5E3C)
val WarmText = Color(0xFF3D2B1F)
val WarmTextLight = Color(0xFF9E8B7D)
val WarmBorder = Color(0xFFEDD9C0)
val WarmGreenBg = Color(0xFFEAF7EF)
val WarmRedBg = Color(0xFFFDECEC)
val WarmYellowBg = Color(0xFFFFF8EC)
val WarmHeaderBrown = Color(0xFF6B3F1E)

// ─── Green Theme ─────────────────────────────────────────────────
val GreenBg = Color(0xFFF1F8F4)
val GreenCard = Color(0xFFFFFFFF)
val GreenHeader = Color(0xFF2E7D52)
val GreenBrown = Color(0xFF2E7D52)

// ─── Blue Theme ──────────────────────────────────────────────────
val BlueBg = Color(0xFFF0F4FF)
val BlueCard = Color(0xFFFFFFFF)
val BlueHeader = Color(0xFF1A4A8A)
val BlueBrown = Color(0xFF1A4A8A)

data class AppSettings(
    val language: String = "English",
    val theme: String = "Warm",
    val fontSize: String = "Medium"
)

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("soil_settings", Context.MODE_PRIVATE)

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("language", settings.language)
            .putString("theme", settings.theme)
            .putString("fontSize", settings.fontSize)
            .apply()
    }

    fun loadSettings(): AppSettings {
        return AppSettings(
            language = prefs.getString("language", "English") ?: "English",
            theme = prefs.getString("theme", "Warm") ?: "Warm",
            fontSize = prefs.getString("fontSize", "Medium") ?: "Medium"
        )
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var usbSensorManager: UsbSensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbSensorManager = UsbSensorManager(this)
        usbSensorManager.initialize()
        setContent { SoilParinaamApp(usbSensorManager) }
    }

    override fun onDestroy() {
        super.onDestroy()
        usbSensorManager.disconnect()
    }
}

@Composable
fun SoilParinaamApp(usbSensorManager: UsbSensorManager) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    var settings by remember { mutableStateOf(settingsManager.loadSettings()) }
    var showSettings by remember { mutableStateOf(false) }

    val soilData: SoilData? by usbSensorManager.soilData.collectAsState()
    val connectionStatus: String by usbSensorManager.connectionStatus.collectAsState()
    val currentDate = remember { mutableStateOf("") }

    // ✅ Fixed LaunchedEffect - now updates date properly
    LaunchedEffect(Unit) {
        while (true) {
            currentDate.value = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            kotlinx.coroutines.delay(60000) // update every minute
        }
    }

    val bgColor = when (settings.theme) {
        "Green" -> GreenBg
        "Blue" -> BlueBg
        else -> WarmBg
    }
    val headerColor = when (settings.theme) {
        "Green" -> GreenHeader
        "Blue" -> BlueHeader
        else -> WarmHeaderBrown
    }
    val sectionColor = when (settings.theme) {
        "Green" -> GreenBrown
        "Blue" -> BlueBrown
        else -> WarmBrown
    }

    val titleSize = when (settings.fontSize) { "Small" -> 18.sp; "Large" -> 26.sp; else -> 22.sp }
    val bodySize = when (settings.fontSize) { "Small" -> 11.sp; "Large" -> 15.sp; else -> 13.sp }
    val valueSize = when (settings.fontSize) { "Small" -> 18.sp; "Large" -> 26.sp; else -> 22.sp }

    val isHindi = settings.language == "Hindi"
    val appTitle = if (isHindi) "🌱 मिट्टी परिणाम" else "🌱 Soil Parinaam"
    val appSubtitle = if (isHindi) "मिट्टी परीक्षण डैशबोर्ड" else "Soil Testing Dashboard"
    val liveParams = if (isHindi) "📊 लाइव मिट्टी पैरामीटर" else "📊 Live Soil Parameters"
    val npkTitle = if (isHindi) "🌿 NPK और लवणता" else "🌿 NPK & Salinity"
    val healthTitle = if (isHindi) "🏥 मिट्टी स्वास्थ्य स्कोर" else "🏥 Soil Health Score"
    val notConnected = if (isHindi) "सेंसर कनेक्ट नहीं है" else "Sensor Not Connected"
    val connectMsg = if (isHindi) "OTG केबल से 8-in-1\nसॉइल सेंसर लगाएं" else "Connect your 8-in-1 Soil\nSensor via OTG cable"
    val findSensor = if (isHindi) "🔍 सेंसर खोजें" else "🔍 Find Sensor"
    val scoreOutOf = if (isHindi) "100 में से स्कोर • लाइव रीडिंग" else "Score out of 100 • Live reading"

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onDismiss = { showSettings = false },
            onSave = { newSettings ->
                settings = newSettings
                settingsManager.saveSettings(newSettings)
                showSettings = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .verticalScroll(rememberScrollState())
    ) {
        // ✅ FIXED HEADER - statusBarsPadding stops clash with phone status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerColor)
                .statusBarsPadding()  // ← THIS fixes the clash
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // App title + subtitle only (removed time — phone already shows it)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(appTitle, fontSize = titleSize, fontWeight = FontWeight.Bold, color = Color(0xFFFFF3E0))
                        Text(appSubtitle, fontSize = 13.sp, color = Color(0xFFFFCC80))
                        Text(currentDate.value, fontSize = 11.sp, color = Color(0xFFFFCC80))
                    }

                    // Settings button only on right
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable { showSettings = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Connection status bar
                val isConnected = connectionStatus.contains("✅")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isConnected) Color(0xFF2E7D52) else Color(0xFFB85C2A),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        connectionStatus,
                        color = Color.White,
                        fontSize = bodySize,
                        fontWeight = FontWeight.Medium
                    )
                    if (isConnected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF69F0AE), CircleShape)
                        )
                    }
                }
            }
        }

        val currentData = soilData

        if (currentData != null) {
            Column(modifier = Modifier.padding(16.dp)) {

                Text(liveParams, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = sectionColor,
                    modifier = Modifier.padding(bottom = 12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoilCard(Modifier.weight(1f), "💧",
                        if (isHindi) "नमी" else "Moisture",
                        if (isHindi) "Moisture" else "नमी",
                        "${currentData.moisture}%", getMoistureStatus(currentData.moisture), valueSize)
                    SoilCard(Modifier.weight(1f), "🌡️",
                        if (isHindi) "तापमान" else "Temperature",
                        if (isHindi) "Temperature" else "तापमान",
                        "${currentData.temperature}°C", getTempStatus(currentData.temperature), valueSize)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoilCard(Modifier.weight(1f), "⚡",
                        if (isHindi) "विद्युत चालकता" else "EC",
                        if (isHindi) "EC" else "विद्युत चालकता",
                        "${currentData.conductivity} µS", getECStatus(currentData.conductivity), valueSize)
                    SoilCard(Modifier.weight(1f), "🧪",
                        if (isHindi) "अम्लता" else "pH Level",
                        if (isHindi) "pH" else "अम्लता",
                        "${currentData.ph}", getPHStatus(currentData.ph), valueSize)
                }

                Spacer(Modifier.height(10.dp))
                Text(npkTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = sectionColor,
                    modifier = Modifier.padding(vertical = 8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NpkCard(Modifier.weight(1f), "N",
                        if (isHindi) "नाइट्रोजन\nNitrogen" else "Nitrogen\nनाइट्रोजन",
                        "${currentData.nitrogen}", "mg/kg", getNPKStatus(currentData.nitrogen, 50, 150), valueSize)
                    NpkCard(Modifier.weight(1f), "P",
                        if (isHindi) "फास्फोरस\nPhosphorus" else "Phosphorus\nफास्फोरस",
                        "${currentData.phosphorus}", "mg/kg", getNPKStatus(currentData.phosphorus, 25, 100), valueSize)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NpkCard(Modifier.weight(1f), "K",
                        if (isHindi) "पोटेशियम\nPotassium" else "Potassium\nपोटेशियम",
                        "${currentData.potassium}", "mg/kg", getNPKStatus(currentData.potassium, 100, 300), valueSize)
                    NpkCard(Modifier.weight(1f), "S",
                        if (isHindi) "लवणता\nSalinity" else "Salinity\nलवणता",
                        "${currentData.salinity}", "mg/kg", getSalinityStatus(currentData.salinity), valueSize)
                }

                Spacer(Modifier.height(16.dp))

                val healthScore = calculateHealthScore(currentData)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(16.dp))
                        .background(WarmCard, RoundedCornerShape(16.dp))
                        .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(healthTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = sectionColor)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        when { healthScore >= 75 -> WarmGreenBg; healthScore >= 50 -> WarmYellowBg; else -> WarmRedBg },
                                        CircleShape
                                    )
                                    .border(
                                        2.dp,
                                        when { healthScore >= 75 -> WarmGreen; healthScore >= 50 -> WarmYellow; else -> WarmRed },
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$healthScore", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    color = when { healthScore >= 75 -> WarmGreen; healthScore >= 50 -> WarmYellow; else -> WarmRed })
                            }
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(
                                    when {
                                        healthScore >= 75 -> if (isHindi) "✅ मिट्टी स्वस्थ है" else "✅ Soil is Healthy"
                                        healthScore >= 50 -> if (isHindi) "⚠️ सुधार जरूरी है" else "⚠️ Improvement Needed"
                                        else -> if (isHindi) "❌ मिट्टी खराब है" else "❌ Poor Soil Health"
                                    },
                                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WarmText
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(scoreOutOf, fontSize = 12.sp, color = WarmTextLight)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

        } else {
            // ✅ FIXED "Not Connected" screen - clean, no duplicate text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(60.dp))

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(Color(0xFFFFE0C8), CircleShape)
                        .border(3.dp, WarmRed.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🔌", fontSize = 50.sp)
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    notConnected,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmRed,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    connectMsg,
                    fontSize = 14.sp,
                    color = WarmTextLight,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(Modifier.height(20.dp))

                // How to connect steps card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WarmYellowBg, RoundedCornerShape(14.dp))
                        .border(1.dp, WarmYellow.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isHindi) "कैसे कनेक्ट करें:" else "How to connect:",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WarmBrown
                        )
                        Text(
                            if (isHindi) "1️⃣  OTG केबल फोन में लगाएं" else "1️⃣  Plug OTG cable into your phone",
                            fontSize = 13.sp, color = WarmText
                        )
                        Text(
                            if (isHindi) "2️⃣  सॉइल सेंसर OTG से जोड़ें" else "2️⃣  Connect soil sensor to OTG",
                            fontSize = 13.sp, color = WarmText
                        )
                        Text(
                            if (isHindi) "3️⃣  नीचे Find Sensor दबाएं" else "3️⃣  Tap Find Sensor below",
                            fontSize = 13.sp, color = WarmText
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { usbSensorManager.initialize() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = headerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(findSensor, fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun SettingsDialog(settings: AppSettings, onDismiss: () -> Unit, onSave: (AppSettings) -> Unit) {
    var language by remember { mutableStateOf(settings.language) }
    var theme by remember { mutableStateOf(settings.theme) }
    var fontSize by remember { mutableStateOf(settings.fontSize) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(20.dp))
                .padding(24.dp)
        ) {
            Column {
                Text("⚙️ Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WarmText)
                Spacer(Modifier.height(20.dp))

                Text("🌐 Language / भाषा", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WarmBrown)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English", "Hindi").forEach { lang ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (language == lang) WarmHeaderBrown else Color(0xFFF5EDE4),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { language = lang }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (lang == "Hindi") "हिंदी" else "English",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (language == lang) Color.White else WarmText
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text("🎨 Theme / थीम", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WarmBrown)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Warm" to Color(0xFF6B3F1E),
                        "Green" to Color(0xFF2E7D52),
                        "Blue" to Color(0xFF1A4A8A)
                    ).forEach { (t, color) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (theme == t) color else Color(0xFFF5EDE4),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    if (theme == t) 2.dp else 0.dp,
                                    color, RoundedCornerShape(10.dp)
                                )
                                .clickable { theme = t }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = if (theme == t) Color.White else WarmText)
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text("🔤 Font Size / फ़ॉन्ट साइज़", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WarmBrown)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Small", "Medium", "Large").forEach { size ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (fontSize == size) WarmHeaderBrown else Color(0xFFF5EDE4),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { fontSize = size }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(size, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = if (fontSize == size) Color.White else WarmText)
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", color = WarmBrown, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onSave(AppSettings(language, theme, fontSize)) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarmHeaderBrown),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save ✓", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SoilCard(modifier: Modifier, icon: String, title: String, subtitle: String, value: String, status: Triple<String, Color, Color>, valueSize: androidx.compose.ui.unit.TextUnit) {
    Box(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .background(WarmCard, RoundedCornerShape(14.dp))
            .border(1.dp, WarmBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 18.sp)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmText)
                    Text(subtitle, fontSize = 10.sp, color = WarmTextLight)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(value, fontSize = valueSize, fontWeight = FontWeight.Bold, color = WarmText)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(status.third, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(status.first, fontSize = 11.sp, color = status.second, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun NpkCard(modifier: Modifier, letter: String, title: String, value: String, unit: String, status: Triple<String, Color, Color>, valueSize: androidx.compose.ui.unit.TextUnit) {
    Box(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .background(WarmCard, RoundedCornerShape(14.dp))
            .border(1.dp, WarmBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(status.third, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(letter, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = status.second)
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    val parts = title.split("\n")
                    Text(parts[0], fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmText)
                    if (parts.size > 1) Text(parts[1], fontSize = 10.sp, color = WarmTextLight)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = valueSize, fontWeight = FontWeight.Bold, color = WarmText)
                Spacer(Modifier.width(4.dp))
                Text(unit, fontSize = 11.sp, color = WarmTextLight, modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(status.third, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(status.first, fontSize = 11.sp, color = status.second, fontWeight = FontWeight.Medium)
            }
        }
    }
}

fun calculateHealthScore(data: SoilData): Int {
    var score = 0
    if (data.moisture in 20f..80f) score += 15
    if (data.temperature in 10f..35f) score += 15
    if (data.conductivity in 0.2f..4.0f) score += 15
    if (data.ph in 5.5f..8.5f) score += 15
    if (data.nitrogen in 50..150) score += 10
    if (data.phosphorus in 25..100) score += 10
    if (data.potassium in 100..300) score += 10
    if (data.salinity <= 4.0f) score += 10
    return score
}

fun getMoistureStatus(v: Float) = when { v < 20 -> Triple("Too Dry", WarmRed, WarmRedBg); v > 80 -> Triple("Too Wet", Color(0xFF1565C0), Color(0xFFE3F2FD)); else -> Triple("Good ✓", WarmGreen, WarmGreenBg) }
fun getTempStatus(v: Float) = when { v < 10 -> Triple("Too Cold", Color(0xFF1565C0), Color(0xFFE3F2FD)); v > 35 -> Triple("Too Hot", WarmRed, WarmRedBg); else -> Triple("Normal ✓", WarmGreen, WarmGreenBg) }
fun getECStatus(v: Float) = when { v < 0.2f -> Triple("Low", WarmYellow, WarmYellowBg); v > 4.0f -> Triple("High", WarmRed, WarmRedBg); else -> Triple("Good ✓", WarmGreen, WarmGreenBg) }
fun getPHStatus(v: Float) = when { v < 5.5f -> Triple("Acidic", WarmRed, WarmRedBg); v > 8.5f -> Triple("Alkaline", WarmYellow, WarmYellowBg); else -> Triple("Normal ✓", WarmGreen, WarmGreenBg) }
fun getNPKStatus(v: Int, low: Int, high: Int) = when { v < low -> Triple("Low", WarmYellow, WarmYellowBg); v > high -> Triple("High", WarmRed, WarmRedBg); else -> Triple("Good ✓", WarmGreen, WarmGreenBg) }
fun getSalinityStatus(v: Float) = when { v > 4.0f -> Triple("High", WarmRed, WarmRedBg); v > 2.0f -> Triple("Medium", WarmYellow, WarmYellowBg); else -> Triple("Good ✓", WarmGreen, WarmGreenBg) }