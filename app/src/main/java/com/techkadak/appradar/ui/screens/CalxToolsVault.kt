package com.techkadak.appradar.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.data.calx.CalxPrefs
import com.techkadak.appradar.data.calx.CalxThemePrefs
import com.techkadak.appradar.data.calx.CalculatorEngine
import com.techkadak.appradar.data.calx.VaultManager
import com.techkadak.appradar.data.calx.VaultMeta
import com.techkadak.appradar.ui.viewmodel.AppRadarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.pow
import java.io.File

private data class ToolDef(val id: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val group: String)

private val tools = listOf(
    ToolDef("emi", "EMI Calculator", Icons.Rounded.CurrencyRupee, "Finance"),
    ToolDef("sip", "SIP Calculator", Icons.Rounded.TrendingUp, "Finance"),
    ToolDef("compound", "Compound Interest", Icons.Rounded.Savings, "Finance"),
    ToolDef("simple", "Simple Interest", Icons.Rounded.Numbers, "Finance"),
    ToolDef("gst", "GST Calculator", Icons.Rounded.ReceiptLong, "Finance"),
    ToolDef("discount", "Discount", Icons.Rounded.LocalOffer, "Finance"),
    ToolDef("percent", "Percentage", Icons.Rounded.Percent, "Daily"),
    ToolDef("age", "Age Calculator", Icons.Rounded.Cake, "Daily"),
    ToolDef("datediff", "Date Difference", Icons.Rounded.Event, "Daily"),
    ToolDef("split", "Split Bill", Icons.Rounded.Group, "Daily"),
    ToolDef("bmi", "BMI", Icons.Rounded.MonitorWeight, "Health"),
    ToolDef("bmr", "BMR", Icons.Rounded.LocalFireDepartment, "Health"),
    ToolDef("calorie", "Calorie", Icons.Rounded.Restaurant, "Health"),
    ToolDef("water", "Water Intake", Icons.Rounded.WaterDrop, "Health"),
    ToolDef("area", "Area", Icons.Rounded.SquareFoot, "Construction"),
    ToolDef("volume", "Volume", Icons.Rounded.ViewInAr, "Construction"),
    ToolDef("paint", "Paint", Icons.Rounded.FormatColorFill, "Construction"),
    ToolDef("mileage", "Fuel Mileage", Icons.Rounded.LocalGasStation, "Daily")
)

// ── Tools ────────────────────────────────────────────────────────────────
@Composable
fun CalxToolsScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    var selected by remember { mutableStateOf<String?>(null) }
    if (selected != null) {
        ToolForm(selected!!, accent, card, textPrimary, textSecondary, onBack = { selected = null })
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tools.groupBy { it.group }.forEach { (group, list) ->
            item { Text(group, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
            items(list, key = { it.id }) { tool ->
                Surface(
                    color = card,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable { selected = tool.id }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(tool.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(tool.label, color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolForm(
    id: String,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
            Text(tools.first { it.id == id }.label, color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        }
        when (id) {
            "emi" -> {
                var p by remember { mutableStateOf("100000") }
                var r by remember { mutableStateOf("10") }
                var n by remember { mutableStateOf("12") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(p, { p = it }, label = { Text("Loan Amount (₹)") })
                OutlinedTextField(r, { r = it }, label = { Text("Annual Rate (%)") })
                OutlinedTextField(n, { n = it }, label = { Text("Months") })
                Button(onClick = {
                    val emi = CalculatorEngine.emi(p.toDoubleOrNull() ?: 0.0, r.toDoubleOrNull() ?: 0.0, n.toIntOrNull() ?: 1)
                    out = "EMI: ₹${"%.2f".format(emi)}\nTotal: ₹${"%.2f".format(emi * (n.toIntOrNull() ?: 1))}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "sip" -> {
                var p by remember { mutableStateOf("10000") }
                var r by remember { mutableStateOf("12") }
                var n by remember { mutableStateOf("12") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(p, { p = it }, label = { Text("Monthly SIP (₹)") })
                OutlinedTextField(r, { r = it }, label = { Text("Expected Return (%)") })
                OutlinedTextField(n, { n = it }, label = { Text("Months") })
                Button(onClick = {
                    val i = (r.toDoubleOrNull() ?: 0.0) / 1200.0
                    val months = n.toIntOrNull() ?: 1
                    val fv = p.toDoubleOrNull() ?: 0.0
                    val total = if (i == 0.0) fv * months else fv * (((1 + i).pow(months) - 1) / i) * (1 + i)
                    out = "Invested: ₹${"%.0f".format(fv * months)}\nMaturity: ₹${"%.2f".format(total)}\nGain: ₹${"%.2f".format(total - fv * months)}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "compound" -> {
                var p by remember { mutableStateOf("10000") }
                var r by remember { mutableStateOf("8") }
                var n by remember { mutableStateOf("5") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(p, { p = it }, label = { Text("Principal (₹)") })
                OutlinedTextField(r, { r = it }, label = { Text("Annual Rate (%)") })
                OutlinedTextField(n, { n = it }, label = { Text("Years") })
                Button(onClick = {
                    val amount = p.toDoubleOrNull() ?: 0.0
                    val total = amount * (1 + (r.toDoubleOrNull() ?: 0.0) / 100.0).pow(n.toDoubleOrNull() ?: 0.0)
                    out = "Amount: ₹${"%.2f".format(total)}\nInterest: ₹${"%.2f".format(total - amount)}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "gst" -> {
                var p by remember { mutableStateOf("10000") }
                var rate by remember { mutableStateOf("18") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(p, { p = it }, label = { Text("Amount (₹)") })
                OutlinedTextField(rate, { rate = it }, label = { Text("GST Rate (%)") })
                Button(onClick = {
                    val amt = p.toDoubleOrNull() ?: 0.0
                    val gst = amt * (rate.toDoubleOrNull() ?: 0.0) / 100.0
                    out = "GST: ₹${"%.2f".format(gst)}\nTotal: ₹${"%.2f".format(amt + gst)}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "discount" -> {
                var p by remember { mutableStateOf("2000") }
                var d by remember { mutableStateOf("20") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(p, { p = it }, label = { Text("Original Price (₹)") })
                OutlinedTextField(d, { d = it }, label = { Text("Discount (%)") })
                Button(onClick = {
                    val amt = p.toDoubleOrNull() ?: 0.0
                    val disc = amt * (d.toDoubleOrNull() ?: 0.0) / 100.0
                    out = "Discount: ₹${"%.2f".format(disc)}\nFinal: ₹${"%.2f".format(amt - disc)}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "percent" -> {
                var v by remember { mutableStateOf("50") }
                var t by remember { mutableStateOf("200") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(v, { v = it }, label = { Text("Value") })
                OutlinedTextField(t, { t = it }, label = { Text("Total") })
                Button(onClick = {
                    out = "${(v.toDoubleOrNull() ?: 0.0) * 100 / (t.toDoubleOrNull() ?: 1.0)}%"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "age" -> {
                var y by remember { mutableStateOf("2000") }
                var m by remember { mutableStateOf("1") }
                var d by remember { mutableStateOf("1") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(y, { y = it }, label = { Text("Birth Year") })
                OutlinedTextField(m, { m = it }, label = { Text("Birth Month") })
                OutlinedTextField(d, { d = it }, label = { Text("Birth Day") })
                Button(onClick = {
                    val today = java.time.LocalDate.now()
                    val bd = runCatching { java.time.LocalDate.of(y.toIntOrNull() ?: 2000, m.toIntOrNull() ?: 1, d.toIntOrNull() ?: 1) }.getOrNull()
                    out = if (bd == null) "Invalid date" else {
                        val years = java.time.temporal.ChronoUnit.YEARS.between(bd, today)
                        "Age: $years years"
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "split" -> {
                var total by remember { mutableStateOf("1000") }
                var people by remember { mutableStateOf("4") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(total, { total = it }, label = { Text("Total (₹)") })
                OutlinedTextField(people, { people = it }, label = { Text("People") })
                Button(onClick = {
                    out = "Each pays: ₹${"%.2f".format((total.toDoubleOrNull() ?: 0.0) / (people.toIntOrNull() ?: 1))}"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Split")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "bmi" -> {
                var w by remember { mutableStateOf("70") }
                var h by remember { mutableStateOf("175") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(w, { w = it }, label = { Text("Weight (kg)") })
                OutlinedTextField(h, { h = it }, label = { Text("Height (cm)") })
                Button(onClick = {
                    val bmi = (w.toDoubleOrNull() ?: 0.0) / ((h.toDoubleOrNull() ?: 1.0) / 100.0).pow(2)
                    val cat = when {
                        bmi < 18.5 -> "Underweight"
                        bmi < 25 -> "Normal"
                        bmi < 30 -> "Overweight"
                        else -> "Obese"
                    }
                    out = "BMI: ${"%.1f".format(bmi)}\nCategory: $cat"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "bmr" -> {
                var w by remember { mutableStateOf("70") }
                var h by remember { mutableStateOf("175") }
                var age by remember { mutableStateOf("30") }
                var gender by remember { mutableStateOf("male") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(w, { w = it }, label = { Text("Weight (kg)") })
                OutlinedTextField(h, { h = it }, label = { Text("Height (cm)") })
                OutlinedTextField(age, { age = it }, label = { Text("Age") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == "male", onClick = { gender = "male" }, label = { Text("Male") })
                    FilterChip(selected = gender == "female", onClick = { gender = "female" }, label = { Text("Female") })
                }
                Button(onClick = {
                    val bw = w.toDoubleOrNull() ?: 0.0
                    val bh = h.toDoubleOrNull() ?: 0.0
                    val ba = age.toIntOrNull() ?: 30
                    val bmr = if (gender == "male") 88.362 + (13.397 * bw) + (4.799 * bh) - (5.677 * ba)
                    else 447.593 + (9.247 * bw) + (3.098 * bh) - (4.330 * ba)
                    out = "BMR: ${"%.0f".format(bmr)} kcal/day (estimate)"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "calorie" -> {
                var w by remember { mutableStateOf("70") }
                var h by remember { mutableStateOf("175") }
                var age by remember { mutableStateOf("30") }
                var activity by remember { mutableStateOf("1.375") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(w, { w = it }, label = { Text("Weight (kg)") })
                OutlinedTextField(h, { h = it }, label = { Text("Height (cm)") })
                OutlinedTextField(age, { age = it }, label = { Text("Age") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1.2" to "Sedentary", "1.375" to "Light", "1.55" to "Moderate", "1.725" to "Active").forEach { (v, l) ->
                        FilterChip(selected = activity == v, onClick = { activity = v }, label = { Text(l) })
                    }
                }
                Button(onClick = {
                    val bmr = 88.362 + (13.397 * (w.toDoubleOrNull() ?: 0.0)) + (4.799 * (h.toDoubleOrNull() ?: 0.0)) - (5.677 * (age.toIntOrNull() ?: 30))
                    out = "Maintenance: ${"%.0f".format(bmr * (activity.toDoubleOrNull() ?: 1.375))} kcal/day (estimate)"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "water" -> {
                var w by remember { mutableStateOf("70") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(w, { w = it }, label = { Text("Weight (kg)") })
                Button(onClick = {
                    out = "Recommendation: ${"%.1f".format((w.toDoubleOrNull() ?: 0.0) * 0.033)} litres/day (estimate)"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "area" -> {
                var l by remember { mutableStateOf("10") }
                var b by remember { mutableStateOf("10") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(l, { l = it }, label = { Text("Length") })
                OutlinedTextField(b, { b = it }, label = { Text("Width") })
                Button(onClick = {
                    out = "Area: ${"%.2f".format((l.toDoubleOrNull() ?: 0.0) * (b.toDoubleOrNull() ?: 0.0))} sq units"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "paint" -> {
                var area by remember { mutableStateOf("100") }
                var coats by remember { mutableStateOf("2") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(area, { area = it }, label = { Text("Wall Area (sq ft)") })
                OutlinedTextField(coats, { coats = it }, label = { Text("Coats") })
                Button(onClick = {
                    val litres = (area.toDoubleOrNull() ?: 0.0) * (coats.toIntOrNull() ?: 1) / 350.0
                    out = "Paint needed: ~${"%.1f".format(litres)} litres"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            "mileage" -> {
                var km by remember { mutableStateOf("100") }
                var fuel by remember { mutableStateOf("5") }
                var out by remember { mutableStateOf("") }
                OutlinedTextField(km, { km = it }, label = { Text("Distance (km)") })
                OutlinedTextField(fuel, { fuel = it }, label = { Text("Fuel Used (L)") })
                Button(onClick = {
                    out = "Mileage: ${"%.1f".format((km.toDoubleOrNull() ?: 0.0) / (fuel.toDoubleOrNull() ?: 1.0))} km/L"
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Calculate")
                }
                if (out.isNotBlank()) ResultCard(out, accent, card)
            }
            else -> {
                Text("Calculator coming soon", color = textSecondary)
            }
        }
    }
}

@Composable
private fun ResultCard(out: String, accent: Color, card: Color) {
    Surface(color = card, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            out.split("\n").forEach { line ->
                Text(line, color = accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Unit Converter ───────────────────────────────────────────────────────
@Composable
fun CalxConverterScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val units = mapOf(
        "Length" to mapOf("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "in" to 0.0254, "ft" to 0.3048, "mile" to 1609.344),
        "Weight" to mapOf("kg" to 1.0, "g" to 0.001, "lb" to 0.453592, "oz" to 0.0283495, "tonne" to 1000.0),
        "Temperature" to emptyMap(),
        "Speed" to mapOf("km/h" to 1.0, "m/s" to 3.6, "mph" to 1.609344),
        "Data" to mapOf("MB" to 1.0, "GB" to 1024.0, "TB" to 1048576.0, "KB" to 0.0009765625)
    )
    var cat by remember { mutableStateOf("Length") }
    var from by remember { mutableStateOf("m") }
    var to by remember { mutableStateOf("km") }
    var value by remember { mutableStateOf("1") }
    var out by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Unit Converter", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            units.keys.forEach { c ->
                FilterChip(selected = cat == c, onClick = {
                    cat = c
                    val keys = units[c]!!.keys.toList()
                    from = keys.getOrElse(0) { "" }
                    to = keys.getOrElse(1) { "" }
                }, label = { Text(c) })
            }
        }
        if (cat == "Temperature") {
            var c by remember { mutableStateOf("25") }
            OutlinedTextField(c, { c = it }, label = { Text("Celsius") })
            Button(onClick = {
                val cv = c.toDoubleOrNull() ?: 0.0
                out = "$cv°C = ${cv * 9 / 5 + 32}°F = ${cv + 273.15}K"
            }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Convert") }
        } else {
            val keys = units[cat]!!.keys.toList()
            if (from !in keys) from = keys.first()
            if (to !in keys) to = keys.getOrElse(1) { keys.first() }
            OutlinedTextField(value, { value = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEach { k ->
                    FilterChip(selected = from == k, onClick = { from = k }, label = { Text(k) })
                }
            }
            Text("to", color = textSecondary, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEach { k ->
                    FilterChip(selected = to == k, onClick = { to = k }, label = { Text(k) })
                }
            }
            Button(onClick = {
                val factorFrom = units[cat]!![from] ?: 1.0
                val factorTo = units[cat]!![to] ?: 1.0
                val result = (value.toDoubleOrNull() ?: 0.0) * factorFrom / factorTo
                out = "$value $from = ${"%.4f".format(result)} $to"
            }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Convert") }
        }
        if (out.isNotBlank()) ResultCard(out, accent, card)
    }
}

// ── Vault ────────────────────────────────────────────────────────────────
@Composable
fun CalxVaultScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<VaultMeta>>(emptyList()) }
    var preview by remember { mutableStateOf<VaultMeta?>(null) }

    LaunchedEffect(Unit) {
        CalxPrefs.pinConfigured(context).collect { ready = it }
        CalxPrefs.vaultMeta(context).collect { items = it }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        uris.forEach { uri ->
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "photo_${System.currentTimeMillis()}.jpg"
            val type = if (name.substringAfterLast('.', "").lowercase() in setOf("mp4", "mov", "avi", "mkv")) "video" else "image"
            scope.launch {
                val imp = withContext(Dispatchers.IO) {
                    val fd = context.contentResolver.openFileDescriptor(uri, "r")
                    val src = File.createTempFile("calx_import", ".tmp", context.cacheDir)
                    fd?.use { f ->
                        android.os.ParcelFileDescriptor.AutoCloseInputStream(f).use { input ->
                            src.outputStream().use { out -> input.copyTo(out) }
                        }
                    }
                    VaultManager.importFile(context, src, name, type)
                }
                if (imp != null) items = items + imp
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!ready) {
            Text("Set up Vault PIN", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(
                "This PIN locks your private photos, videos and notes. It is stored only as a secure hash — never as plain text. (Min 4 digits)",
                color = textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(pinInput, { pinInput = it.filter { ch -> ch.isDigit() }.take(6) }, label = { Text("Create PIN") }, singleLine = true)
            Button(
                onClick = {
                    if (pinInput.length >= 4) {
                        scope.launch { CalxPrefs.configurePin(context, pinInput); ready = true }
                    }
                },
                enabled = pinInput.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create PIN") }
        } else if (!unlocked) {
            Text("Vault Locked", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text("Enter your PIN", color = textSecondary, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(pinInput, { pinInput = it.filter { ch -> ch.isDigit() }.take(6) }, label = { Text("PIN") }, singleLine = true)
            if (wrongPin) {
                Text("Wrong PIN — try again", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    scope.launch {
                        if (CalxPrefs.verifyPin(context, pinInput)) {
                            unlocked = true
                            wrongPin = false
                            pinInput = ""
                        } else {
                            wrongPin = true
                            pinInput = ""
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Unlock") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Private Vault", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                TextButton(onClick = { unlocked = false }) { Text("Lock") }
            }
            Text(
                "Files are encrypted with AES-256-GCM using your device's Keystore. Decrypted copies exist only temporarily in cache.",
                color = textSecondary,
                style = MaterialTheme.typography.labelSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Photos/Videos")
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        val total = VaultManager.storageBytes(context)
                        items = items + VaultMeta(id = "note_${System.currentTimeMillis()}", name = "Vault info", type = "note", sizeBytes = total)
                    }
                }, shape = RoundedCornerShape(12.dp)) {
                    Text("Storage Info")
                }
            }

            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(48.dp), tint = textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Text("Vault is empty", color = textSecondary)
                        Text("Import photos or videos to hide them securely.", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { meta ->
                        if (meta.type == "note") {
                            Surface(color = card, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { preview = meta }) {
                                Column(Modifier.padding(10.dp)) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accent)
                                    Text(meta.name, color = textPrimary, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                }
                            }
                        } else {
                            var bitmap by remember(meta.id) { mutableStateOf<android.graphics.Bitmap?>(null) }
                            LaunchedEffect(meta.id) {
                                bitmap = withContext(Dispatchers.IO) {
                                    val tmp = VaultManager.decryptToCache(context, meta) ?: return@withContext null
                                    try {
                                        val bmp = android.graphics.BitmapFactory.decodeFile(tmp.absolutePath)
                                        bmp
                                    } finally {
                                        tmp.delete()
                                    }
                                }
                            }
                            Surface(color = card, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { preview = meta }) {
                                Box {
                                    if (bitmap != null) {
                                        Image(bitmap!!.asImageBitmap(), contentDescription = meta.name, modifier = Modifier.fillMaxWidth().height(90.dp), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, tint = textSecondary)
                                        }
                                    }
                                    if (meta.type == "video") {
                                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    preview?.let { meta ->
        AlertDialog(
            onDismissRequest = { preview = null },
            containerColor = card,
            title = { Text(meta.name, color = textPrimary, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Size: ${com.techkadak.appradar.data.repository.AppRadarRepository.formatBytes(meta.sizeBytes)}", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("Stored encrypted (AES-256-GCM).", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        VaultManager.exportToDownloads(context, meta)
                        preview = null
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp)) {
                    Text("Export to Downloads")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    VaultManager.deleteFile(context, meta.id)
                    items = items.filterNot { it.id == meta.id }
                    preview = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = { preview = null }) { Text("Close") }
            }
        )
    }
}

// ── Notes ────────────────────────────────────────────────────────────────
@Composable
fun CalxNotesScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var text by remember { mutableStateOf("") }
    val context = LocalContext.current
    LaunchedEffect(Unit) { CalxPrefs.notes(context).collect { text = it } }

    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Private Notes", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        Text(
            "Stored encrypted on this device. Available only in this app.",
            color = textSecondary,
            style = MaterialTheme.typography.labelSmall
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            placeholder = { Text("Write here…") }
        )
        Button(onClick = { scope.launch { CalxPrefs.saveNotes(context, text) } }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Save Notes")
        }
    }
}

// ── Theme Studio ─────────────────────────────────────────────────────────
@Composable
fun CalxThemeScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    onSave: (CalxThemePrefs) -> Unit
) {
    var dark by remember { mutableStateOf(theme.useDark) }
    var accHex by remember { mutableLongStateOf(theme.accentHex) }
    var bgHex by remember { mutableLongStateOf(theme.backgroundHex) }

    val accents = listOf(0xFF00CBA5L, 0xFFB7FF2AL, 0xFFFF3D71L, 0xFFA66BFFL, 0xFF35DDF2L, 0xFFFFC24DL)
    val bgs = listOf(0xFF191B25L, 0xFF000000L, 0xFF20232EL, 0xFF1A1A2EL)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Theme Studio", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Dark theme", color = textPrimary, modifier = Modifier.weight(1f))
            Switch(checked = dark, onCheckedChange = { dark = it })
        }
        Text("Accent colour", color = textSecondary, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            accents.forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(hex))
                        .clickable { accHex = hex }
                )
            }
        }
        Text("Background", color = textSecondary, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bgs.forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(hex))
                        .clickable { bgHex = hex }
                )
            }
        }
        Button(onClick = { onSave(CalxThemePrefs(dark, accHex, bgHex)) }, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Apply Theme")
        }
        Text("Ready-made: Liquid Glass, Cyberpunk Neon, Minimal Black, Pure AMOLED, Material You, Soft Pastel, Gradient Glass, Chrome Metallic, Retro Pixel Art, Y2K 3D — these map onto the accent/background engine.", color = textSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

// ── Updates ──────────────────────────────────────────────────────────────
@Composable
fun CalxUpdatesScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    vm: AppRadarViewModel
) {
    var state by remember { mutableStateOf<String>("idle") }
    LaunchedEffect(Unit) {
        vm.appUpdateState.collect { s ->
            state = when (s) {
                is com.techkadak.appradar.data.update.AppUpdateState.Available -> "available"
                is com.techkadak.appradar.data.update.AppUpdateState.UpToDate -> "latest"
                is com.techkadak.appradar.data.update.AppUpdateState.Error -> "error"
                else -> state
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Update Center", color = textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        Surface(color = card, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Current version: v${com.techkadak.appradar.BuildConfig.VERSION_NAME}", color = textPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("Version code: ${com.techkadak.appradar.BuildConfig.VERSION_CODE}", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                when (state) {
                    "checking" -> Text("Checking…", color = accent, style = MaterialTheme.typography.bodySmall)
                    "available" -> Text("An update is available — use the popup/banner to install.", color = accent, style = MaterialTheme.typography.bodySmall)
                    "latest" -> Text("You're on the latest version.", color = accent, style = MaterialTheme.typography.bodySmall)
                    "error" -> Text("Could not reach the update server. Try again.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Button(
            onClick = {
                state = "checking"
                vm.checkForAppUpdate()
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Check for Updates")
        }
        Text(
            "Updates install over your existing version — same package & signature, data kept.",
            color = textSecondary,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
