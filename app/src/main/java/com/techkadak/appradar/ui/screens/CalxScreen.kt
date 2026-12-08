package com.techkadak.appradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.calx.CalxHistoryEntry
import com.techkadak.appradar.data.calx.CalxPrefs
import com.techkadak.appradar.data.calx.CalxThemePrefs
import com.techkadak.appradar.data.calx.CalculatorEngine
import com.techkadak.appradar.ui.viewmodel.AppRadarViewModel
import kotlinx.coroutines.launch

private enum class CalxSection(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DASH("Home", Icons.Rounded.Dashboard),
    CALC("Calculator", Icons.Rounded.Calculate),
    TOOLS("Tools", Icons.Rounded.Handyman),
    CONVERT("Convert", Icons.Rounded.SwapHoriz),
    VAULT("Vault", Icons.Rounded.Lock),
    NOTES("Notes", Icons.Rounded.EditNote),
    THEME("Theme", Icons.Rounded.Palette),
    UPDATES("Updates", Icons.Rounded.SystemUpdate)
}

@Composable
fun CalxScreen(vm: AppRadarViewModel) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(CalxSection.DASH) }
    val scope = rememberCoroutineScope()

    // CALCX theme (local to this tab)
    var theme by remember { mutableStateOf(CalxThemePrefs()) }
    LaunchedEffect(Unit) {
        CalxPrefs.theme(context).collect { theme = it }
    }
    val bg = Color(if (theme.useDark) theme.backgroundHex else 0xFFF2F4F7)
    val card = Color(if (theme.useDark) 0xFF20232E else 0xFFFFFFFF)
    val accent = Color(theme.accentHex)
    val textPrimary = Color(if (theme.useDark) 0xFFF5F6FA else 0xFF16181D)
    val textSecondary = Color(if (theme.useDark) 0xFFA4AAB8 else 0xFF5F6673)

    Column(modifier = Modifier.fillMaxSize().background(bg)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CALCX", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = accent)
            Spacer(Modifier.weight(1f))
            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = textSecondary)
        }

        // Section chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalxSection.entries.forEach { sec ->
                val selected = section == sec
                Surface(
                    color = if (selected) accent else card,
                    contentColor = if (selected) Color.White else textSecondary,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable { section = sec }
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(sec.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(sec.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (section) {
            CalxSection.DASH -> CalxDashboard(theme, accent, card, textPrimary, textSecondary, onOpen = { section = it }, vm)
            CalxSection.CALC -> CalxCalculatorScreen(theme, accent, card, textPrimary, textSecondary, scope)
            CalxSection.TOOLS -> CalxToolsScreen(theme, accent, card, textPrimary, textSecondary)
            CalxSection.CONVERT -> CalxConverterScreen(theme, accent, card, textPrimary, textSecondary)
            CalxSection.VAULT -> CalxVaultScreen(theme, accent, card, textPrimary, textSecondary)
            CalxSection.NOTES -> CalxNotesScreen(theme, accent, card, textPrimary, textSecondary, scope)
            CalxSection.THEME -> CalxThemeScreen(theme, accent, card, textPrimary, textSecondary, onSave = { scope.launch { CalxPrefs.saveTheme(context, it) } })
            CalxSection.UPDATES -> CalxUpdatesScreen(theme, accent, card, textPrimary, textSecondary, vm)
        }
    }
}

@Composable
private fun CalxQuickCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    card: Color,
    textPrimary: Color,
    onClick: () -> Unit
) {
    Surface(
        color = card,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = accent.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(8.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(label, color = textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CalxDashboard(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    onOpen: (CalxSection) -> Unit,
    vm: AppRadarViewModel
) {
    var pinReady by remember { mutableStateOf(false) }
    var historyCount by remember { mutableStateOf(0) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CalxPrefs.pinConfigured(context).collect { pinReady = it }
        CalxPrefs.history(context).collect { historyCount = it.size }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("CALCX", color = accent, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text("Ultimate Smart Calculator & Private Vault", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Text("• Advanced Calculator  • 20+ Tools  • Unit Converter", color = textPrimary, style = MaterialTheme.typography.bodySmall)
                Text("• Secure Photo/Vault  • PIN Lock  • Themes", color = textPrimary, style = MaterialTheme.typography.bodySmall)
            }
        }
        CalxQuickCard(Icons.Rounded.Calculate, "Calculator — Basic / Scientific / Programmer", accent, card, textPrimary) { onOpen(CalxSection.CALC) }
        CalxQuickCard(Icons.Rounded.Handyman, "Tools — EMI, GST, BMI, Age, Date…", accent, card, textPrimary) { onOpen(CalxSection.TOOLS) }
        CalxQuickCard(Icons.Rounded.SwapHoriz, "Unit Converter", accent, card, textPrimary) { onOpen(CalxSection.CONVERT) }
        CalxQuickCard(Icons.Rounded.Lock, if (pinReady) "Vault — Locked & Secure" else "Vault — Set up PIN", accent, card, textPrimary) { onOpen(CalxSection.VAULT) }
        CalxQuickCard(Icons.Rounded.EditNote, "Private Notes (encrypted)", accent, card, textPrimary) { onOpen(CalxSection.NOTES) }
        CalxQuickCard(Icons.Rounded.Palette, "Theme Studio", accent, card, textPrimary) { onOpen(CalxSection.THEME) }
        CalxQuickCard(Icons.Rounded.SystemUpdate, "Update Center", accent, card, textPrimary) { onOpen(CalxSection.UPDATES) }
        Text("History: $historyCount saved calculations", color = textSecondary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
    }
}

// ── Calculator UI ────────────────────────────────────────────────────────
@Composable
private fun CalxCalculatorScreen(
    theme: CalxThemePrefs,
    accent: Color,
    card: Color,
    textPrimary: Color,
    textSecondary: Color,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var mode by remember { mutableStateOf("basic") }
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var liveHistory by remember { mutableStateOf<List<CalxHistoryEntry>>(emptyList()) }
    val context = LocalContext.current
    // programmer state
    var pLeft by remember { mutableLongStateOf(0L) }
    var pRight by remember { mutableLongStateOf(0L) }
    var pOp by remember { mutableStateOf("+") }
    var pBase by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) { CalxPrefs.history(context).collect { liveHistory = it } }

    fun saveEntry(expression: String, res: String) {
        val entry = CalxHistoryEntry(expression = expression, result = res, mode = mode)
        scope.launch { CalxPrefs.saveHistory(context, (listOf(entry) + liveHistory).take(300)) }
    }

    fun press(ch: String) {
        when (ch) {
            "C" -> { expr = ""; result = "" }
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                if (mode == "programmer") {
                    val r = CalculatorEngine.programmerEval(pLeft, pRight, pOp)
                    result = CalculatorEngine.formatBase(r, pBase)
                    saveEntry("${CalculatorEngine.formatBase(pLeft, pBase)} $pOp ${CalculatorEngine.formatBase(pRight, pBase)}", result)
                } else {
                    val v = CalculatorEngine.evaluate(expr)
                    result = if (v == null) "Error" else if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                    saveEntry(expr, result)
                }
            }
            else -> expr += ch
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Mode chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("basic" to "Basic", "scientific" to "Scientific", "programmer" to "Programmer").forEach { (id, label) ->
                FilterChip(selected = mode == id, onClick = { mode = id }, label = { Text(label) })
            }
        }

        // Display
        Surface(color = card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    expr.ifBlank { "0" },
                    color = textSecondary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
                Text(
                    result.ifBlank { "" },
                    color = accent,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
        }

        if (mode == "programmer") {
            // Programmer inputs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2 to "BIN", 8 to "OCT", 10 to "DEC", 16 to "HEX").forEach { (base, label) ->
                    FilterChip(selected = pBase == base, onClick = { pBase = base }, label = { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = pLeft.toString(), onValueChange = { pLeft = it.toLongOrNull() ?: 0L }, modifier = Modifier.weight(1f), label = { Text("A") })
                OutlinedTextField(value = pRight.toString(), onValueChange = { pRight = it.toLongOrNull() ?: 0L }, modifier = Modifier.weight(1f), label = { Text("B") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("+", "-", "*", "/", "%", "&", "|", "^", "<<", ">>").forEach { op ->
                    FilterChip(selected = pOp == op, onClick = { pOp = op }, label = { Text(op) })
                }
            }
            OutlinedButton(onClick = { press("=") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text("Evaluate")
            }
        } else {
            // Keypad
            val rows = if (mode == "scientific") {
                listOf(
                    listOf("sin(", "cos(", "tan(", "ln(", "log(", "√("),
                    listOf("π", "e", "^", "!", "%", "("),
                    listOf("7", "8", "9", "÷", "⌫", ")"),
                    listOf("4", "5", "6", "×", "C", "√"),
                    listOf("1", "2", "3", "-", "(", ")" ),
                    listOf("0", ".", "=", "+", "0", "0")
                )
            } else {
                listOf(
                    listOf("C", "⌫", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "=", "=")
                )
            }
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "%", "^", "!", "=", "C", "⌫")
                        val isEq = key == "="
                        Button(
                            onClick = {
                                when (key) {
                                    "÷" -> press("/")
                                    "×" -> press("*")
                                    "√" -> press("sqrt(")
                                    "√(" -> press("sqrt(")
                                    "π" -> press("pi")
                                    else -> press(key)
                                }
                            },
                            modifier = Modifier.weight(1f).height(if (mode == "basic") 52.dp else 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEq) accent else if (isOp) accent.copy(alpha = 0.16f) else card,
                                contentColor = if (isEq) Color.White else if (isOp) accent else textPrimary
                            )
                        ) {
                            Text(key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Mini history
        if (liveHistory.isNotEmpty()) {
            Text("Recent", color = textSecondary, style = MaterialTheme.typography.labelLarge)
            liveHistory.take(4).forEach { h ->
                Surface(color = card, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(h.expression, color = textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("= ${h.result}", color = accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
