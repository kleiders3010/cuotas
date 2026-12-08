package com.jurisgames.cuotas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

const val SOURCE_URL = "https://github.com/kleiders3010/cuotas"
const val PRIVACY_URL = "https://apps.jurisgames.com/privacy/"

/** "diciembre 2026" / "December 2026". */
fun monthName(month: Int, locale: Locale = Locale.getDefault()): String =
    Months.toYearMonth(month).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)).replaceFirstChar { it.titlecase(locale) }

/** A purchase being written in the add/edit dialog; [open] false = no dialog. Kept through rotation (APP-RULES 148). */
data class Draft(val open: Boolean = false, val id: Long = 0, val name: String = "", val cuota: String = "", val count: String = "", val first: Int = 0)

val DraftSaver = Saver<Draft, List<Any>>(
    save = { listOf(it.open, it.id, it.name, it.cuota, it.count, it.first) },
    restore = { Draft(it[0] as Boolean, it[1] as Long, it[2] as String, it[3] as String, it[4] as String, it[5] as Int) },
)

/** The way an amount goes into a text field: no "$", cents only when there are any ("16.666,67"). */
fun plainAmount(v: Double, locale: Locale = Locale.getDefault()): String =
    java.text.DecimalFormat("#,##0.##", java.text.DecimalFormatSymbols.getInstance(locale)).format(v)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuotasApp(env: Env) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var changed by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(Draft()) }
    // what a menu action did, on the screen itself (APP-RULE 265), until closed or the next one
    var notice by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun undoable(s: String, undo: () -> Unit) {
        scope.launch {
            if (snackbar.showSnackbar(s, actionLabel = tr("Undo"), withDismissAction = false, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo()
        }
    }
    // Back goes from My installments to Compare before it leaves the app (APP-RULES 170)
    BackHandler(enabled = tab != 0) { tab = 0 }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(tr("Cuotas"), modifier = Modifier.testTag("title")) },
                actions = {
                    Box {
                        val moreName = tr("More options")
                        IconButton(onClick = { menu = true }, modifier = Modifier.testTag("menu").semantics { contentDescription = moreName }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(tr("Save a backup")) }, modifier = Modifier.testTag("backupMenu"), onClick = {
                                menu = false
                                val name = tr("Cuotas backup {date}.txt", "date" to java.time.LocalDate.now())
                                env.saveFile(name, env.purchases.backup().toByteArray()) { ok ->
                                    notice = if (ok) tr("Backup saved. It's a plain text file with your purchases, not encrypted.") else tr("Couldn't save it")
                                }
                            })
                            DropdownMenuItem(text = { Text(tr("Restore from a backup")) }, modifier = Modifier.testTag("restoreMenu"), onClick = {
                                menu = false
                                env.openText { text ->
                                    if (text == null) return@openText
                                    notice = restoredText(env.purchases.restoreFrom(text))
                                    changed++
                                    tab = 1
                                }
                            })
                            // in the menu itself (Kleider, 2026-11-21: "Make sure users always have an easy way to give feedback or report bugs on ALL our apps")
                            DropdownMenuItem(text = { Text(tr("Send feedback")) }, onClick = { menu = false; feedback = true }, modifier = Modifier.testTag("feedbackMenu"))
                            DropdownMenuItem(text = { Text(tr("About")) }, onClick = { menu = false; about = true }, modifier = Modifier.testTag("aboutMenu"))
                        }
                    }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                PrimaryTabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(tr("Compare")) }, modifier = Modifier.testTag("tabCompare"))
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(tr("My installments")) }, modifier = Modifier.testTag("tabMine"))
                }
                if (notice.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).testTag("notice").semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(notice, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    val closeName = tr("Close")
                    TextButton(onClick = { notice = "" }, modifier = Modifier.semantics { contentDescription = closeName }) { Text("✕") }
                }
                when (tab) {
                    0 -> CompareScreen(env, onAdd = { cuota, count, firstToday ->
                        val now = Months.now()
                        draft = Draft(open = true, cuota = plainAmount(cuota), count = count.toString(), first = if (firstToday) now else now + 1)
                    })
                    else -> MineScreen(env, changed, onChanged = { changed++ }, undoable = ::undoable,
                        onAdd = { draft = Draft(open = true, first = Months.now() + 1) },
                        onEdit = { p -> draft = Draft(true, p.id, p.name, plainAmount(p.cuotaCents / 100.0), p.count.toString(), p.firstMonth) })
                }
            }
        }
    }
    if (draft.open) PurchaseDialog(draft, onChange = { draft = it }, onClose = { draft = Draft() }, onSave = { p ->
        val ok = env.purchases.put(p)
        if (ok) {
            draft = Draft(); changed++
            notice = if (p.id == 0L) tr("Added to My installments: {name}", "name" to cleanName(p.name)) else ""
            tab = 1
        }
        ok
    })
    if (feedback) FeedbackDialog(env, onSent = { feedback = false; notice = tr("Thanks! Your message was sent.") }, onClose = { feedback = false })
    if (about) AlertDialog(
        onDismissRequest = { about = false },
        confirmButton = { TextButton(onClick = { about = false }) { Text(tr("Close")) } },
        dismissButton = {
            Row {
                TextButton(onClick = { env.openLink(SOURCE_URL) }, modifier = Modifier.testTag("source")) { Text(tr("Source code")) }
                TextButton(onClick = { env.openLink(PRIVACY_URL) }, modifier = Modifier.testTag("privacy")) { Text(tr("Privacy")) }
            }
        },
        title = { Text(tr("About Cuotas")) },
        text = {
            Text(tr("Version {v}. Free and open source (Apache-2.0), no ads, no account. Your purchases stay on this phone. The comparison is an estimate: it depends on the monthly rate you write.", "v" to env.version), modifier = Modifier.testTag("aboutText"))
        },
    )
}

/** A field's error, right under it (APP-RULES 177). */
@Composable
private fun FieldError(text: String?, tag: String) {
    if (text != null) Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag(tag))
}

/** A switch or tick whose whole row, words included, is the control (APP-RULES 167). */
@Composable
private fun ToggleRow(label: String, on: Boolean, tag: String, checkbox: Boolean = false, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = if (checkbox) Role.Checkbox else Role.Switch, onValueChange = onChange).testTag(tag),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (checkbox) { Checkbox(on, null); Text(label, Modifier.weight(1f)) }
        else { Text(label, Modifier.weight(1f)); Switch(on, null) }
    }
}

/** Everything the Compare screen reads from its fields; null parts are missing or unreadable. */
data class CompareFields(val cash: String, val cashIsDiscount: Boolean, val count: String, val cuota: String, val cuotaIsTotal: Boolean, val rate: String, val firstToday: Boolean) {
    data class Read(val input: Calc.Input?, val cashError: String?, val countError: String?, val cuotaError: String?, val rateError: String?)

    /** The comparison when every field reads, and an error for each written field that doesn't (APP-RULES 164). */
    fun read(decimalComma: Boolean, locale: Locale = Locale.getDefault()): Read {
        val example = Money.format(150_000.0, locale)
        val n = count.trim().toIntOrNull()?.takeIf { it in 1..Calc.MAX_COUNT }
        val countError = if (count.isNotBlank() && n == null) tr("Write how many installments, from 1 to {max}", "max" to Calc.MAX_COUNT) else null
        val c = Money.parse(cuota, decimalComma)?.takeIf { it > 0 && it < 1e12 }
        val cuotaError = if (cuota.isNotBlank() && c == null) tr("Write an amount, like {x}", "x" to example) else null
        val each = if (c == null || n == null) null else if (cuotaIsTotal) c / n else c
        val cashRead = Money.parse(cash, decimalComma)
        val cashV = when {
            cashIsDiscount -> cashRead?.takeIf { it in 0.0..99.0 }?.let { d -> each?.let { Calc.cashFromDiscount(it * n!!, d) } }
            else -> cashRead?.takeIf { it > 0 && it < 1e12 }
        }
        val cashError = when {
            cash.isBlank() -> null
            cashIsDiscount && (cashRead == null || cashRead !in 0.0..99.0) -> tr("Write a discount from 0 to 99 %")
            !cashIsDiscount && cashV == null -> tr("Write an amount, like {x}", "x" to example)
            else -> null
        }
        val r = Money.parse(rate, decimalComma)?.takeIf { it in 0.0..100.0 }
        val rateError = if (rate.isNotBlank() && r == null) tr("Write a monthly rate from 0 to 100 %") else null
        val input = if (cashV != null && cashV > 0 && each != null && r != null) Calc.Input(cashV, each, n!!, r / 100, firstToday) else null
        return Read(input, cashError, countError, cuotaError, rateError)
    }
}

/** The result in words, line by line (headline first). Plain function so the wording is unit tested. */
fun resultLines(i: Calc.Input, r: Calc.Result, locale: Locale = Locale.getDefault()): List<String> {
    val m = { v: Double -> Money.format(v, locale) }
    val p = { v: Double -> Money.percent(v, locale) }
    val out = mutableListOf<String>()
    out += when (r.best) {
        Calc.Best.CUOTAS -> tr("Installments are cheaper")
        Calc.Best.CASH -> tr("Paying cash is cheaper")
        Calc.Best.SAME -> tr("It comes out about the same")
    }
    out += when (r.best) {
        Calc.Best.CUOTAS -> tr("You keep {x} in today's money by paying in installments.", "x" to m(r.saving))
        Calc.Best.CASH -> tr("Paying cash saves {x} in today's money.", "x" to m(-r.saving))
        Calc.Best.SAME -> tr("The difference is under {x}.", "x" to m(Calc.tolerance(i.cash)))
    }
    out += tr("In today's money the installments are worth {pv}; cash is {cash}.", "pv" to m(r.presentValue), "cash" to m(i.cash))
    out += if (i.count == 1) tr("1 installment of {c}.", "c" to m(i.cuota))
    else tr("{n} installments of {c}: {total} in all.", "n" to i.count, "c" to m(i.cuota), "total" to m(r.total))
    val tol = Calc.tolerance(i.cash) / i.cash
    out += when {
        r.surcharge > tol -> tr("That is {p} more than cash.", "p" to p(r.surcharge))
        r.surcharge < -tol -> tr("That is {p} less than cash.", "p" to p(-r.surcharge))
        else -> tr("The same as cash: no interest.")
    }
    out += when (val b = r.breakEven) {
        null -> tr("Paying cash is cheaper even with very high inflation.")
        0.0 -> tr("Installments are cheaper at any inflation: they add up to no more than cash.")
        else -> tr("Installments are cheaper if prices go up more than {p} a month.", "p" to Money.percent(b, locale))
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompareScreen(env: Env, onAdd: (cuota: Double, count: Int, firstToday: Boolean) -> Unit) {
    var cash by rememberSaveable { mutableStateOf("") }
    var cashIsDiscount by rememberSaveable { mutableStateOf(false) }
    var count by rememberSaveable { mutableStateOf("") }
    var cuota by rememberSaveable { mutableStateOf("") }
    var cuotaIsTotal by rememberSaveable { mutableStateOf(false) }
    var rate by rememberSaveable { mutableStateOf(env.settings.lastRate) }
    var firstToday by rememberSaveable { mutableStateOf(false) }
    val dc = remember { Money.decimalComma() }
    val read = CompareFields(cash, cashIsDiscount, count, cuota, cuotaIsTotal, rate, firstToday).read(dc)
    // the rate is kept for next time once it reads
    LaunchedEffect(rate, read.rateError) { if (rate.isNotBlank() && read.rateError == null) env.settings.lastRate = rate }
    val amount = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Pay cash or in installments? Write both prices and how much you expect prices to go up each month."), style = MaterialTheme.typography.bodyMedium)

        Text(tr("Cash"), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !cashIsDiscount, onClick = { cashIsDiscount = false }, label = { Text(tr("Price")) }, modifier = Modifier.testTag("cashAmount"))
            FilterChip(selected = cashIsDiscount, onClick = { cashIsDiscount = true }, label = { Text(tr("% off")) }, modifier = Modifier.testTag("cashDiscount"))
        }
        OutlinedTextField(cash, { cash = it.take(20) }, singleLine = true, keyboardOptions = amount, isError = read.cashError != null,
            label = { Text(if (cashIsDiscount) tr("Discount for paying cash (%)") else tr("Cash price")) }, modifier = Modifier.fillMaxWidth().testTag("cash"))
        FieldError(read.cashError, "cashError")

        Text(tr("Installments"), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(count, { count = it.filter(Char::isDigit).take(3) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = read.countError != null, label = { Text(tr("How many installments")) }, modifier = Modifier.fillMaxWidth().testTag("count"))
        FieldError(read.countError, "countError")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !cuotaIsTotal, onClick = { cuotaIsTotal = false }, label = { Text(tr("Each installment")) }, modifier = Modifier.testTag("cuotaEach"))
            FilterChip(selected = cuotaIsTotal, onClick = { cuotaIsTotal = true }, label = { Text(tr("Total in installments")) }, modifier = Modifier.testTag("cuotaTotal"))
        }
        OutlinedTextField(cuota, { cuota = it.take(20) }, singleLine = true, keyboardOptions = amount, isError = read.cuotaError != null,
            label = { Text(if (cuotaIsTotal) tr("Total in installments") else tr("Each installment")) }, modifier = Modifier.fillMaxWidth().testTag("cuota"))
        FieldError(read.cuotaError, "cuotaError")
        ToggleRow(tr("The first installment is paid today"), firstToday, "firstToday") { firstToday = it }
        Text(tr("With a credit card the first one usually comes with next month's statement: leave this off."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text(tr("Inflation"), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(rate, { rate = it.take(8) }, singleLine = true, keyboardOptions = amount, isError = read.rateError != null,
            label = { Text(tr("Expected monthly inflation (%)")) }, modifier = Modifier.fillMaxWidth().testTag("rate"))
        FieldError(read.rateError, "rateError")
        Text(tr("How much you expect prices to go up each month. If the money would sit in a fixed-term deposit or an account that pays interest, use its monthly rate instead (the annual rate divided by 12)."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        val input = read.input
        if (input == null) {
            Text(tr("Fill in the four fields to see which is cheaper."), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp).testTag("waiting"))
        } else {
            val result = remember(input) { Calc.compare(input) }
            val lines = resultLines(input, result)
            Card(Modifier.fillMaxWidth().padding(top = 8.dp).testTag("result").semantics { liveRegion = LiveRegionMode.Polite },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lines[0], style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("verdict"))
                    for (l in lines.drop(1)) Text(l, style = MaterialTheme.typography.bodyMedium)
                    Text(tr("An estimate: it depends on the rate you wrote."), style = MaterialTheme.typography.bodySmall)
                }
            }
            FilledTonalButton(onClick = { onAdd(input.cuota, input.count, input.firstToday) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("addFromCompare")) {
                Text(tr("I bought it in installments: add to My installments"))
            }
        }
        TextButton(onClick = { cash = ""; count = ""; cuota = ""; firstToday = false }, enabled = cash.isNotEmpty() || count.isNotEmpty() || cuota.isNotEmpty(),
            modifier = Modifier.align(Alignment.End).testTag("clearFields")) { Text(tr("Clear the prices")) }
    }
}

@Composable
private fun MineScreen(env: Env, changed: Int, onChanged: () -> Unit, undoable: (String, () -> Unit) -> Unit, onAdd: () -> Unit, onEdit: (Purchase) -> Unit) {
    val now = remember { Months.now() }
    val all = remember(changed) { env.purchases.all() }
    val list = remember(all) { Plan.sorted(all, now) }
    val m = { cents: Long -> Money.format(cents / 100.0) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Card(Modifier.fillMaxWidth().testTag("summary")) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("This month ({month})", "month" to monthName(now)), style = MaterialTheme.typography.bodyMedium)
                    Text(m(Plan.dueIn(all, now)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("dueNow"))
                    Text(tr("Next month: {x}", "x" to m(Plan.dueIn(all, now + 1))), modifier = Modifier.testTag("dueNext"))
                    Text(tr("Left to pay, this month included: {x}", "x" to m(Plan.leftFrom(all, now))), modifier = Modifier.testTag("left"))
                    Plan.freeFrom(all, now)?.let { Text(tr("Nothing due from {month} on.", "month" to monthName(it)), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        if (all.any { !it.finishedBefore(now + 1) || it.firstMonth > now }) item {
            Column(Modifier.fillMaxWidth().testTag("months")) {
                Text(tr("Coming months"), style = MaterialTheme.typography.titleMedium)
                for (k in 2..6) {
                    val due = Plan.dueIn(all, now + k)
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(monthName(now + k), Modifier.weight(1f))
                        Text(m(due), fontWeight = if (due > 0) FontWeight.Medium else FontWeight.Normal)
                    }
                }
            }
        }
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add")) { Text(tr("Add a purchase in installments")) }
        }
        if (list.isEmpty()) item {
            // APP-RULES 141: the empty screen names the next step
            Text(tr("Write down what you're paying in installments to see what each month brings."), modifier = Modifier.testTag("empty"))
        }
        items(list, key = { it.id }) { p -> PurchaseRow(p, now, onEdit) {
            env.purchases.remove(p.id); onChanged()
            undoable(tr("Deleted “{name}”", "name" to p.name.take(40))) { env.purchases.restore(listOf(p)); onChanged() }
        } }
        if (all.any { it.finishedBefore(now) }) item {
            TextButton(onClick = {
                val gone = env.purchases.removeFinished(now)
                onChanged()
                if (gone.isNotEmpty()) undoable(if (gone.size == 1) tr("Removed 1 finished purchase") else tr("Removed {n} finished purchases", "n" to gone.size)) {
                    env.purchases.restore(gone); onChanged()
                }
            }, modifier = Modifier.testTag("removeFinished")) { Text(tr("Remove the finished ones")) }
        }
    }
}

@Composable
private fun PurchaseRow(p: Purchase, now: Int, onEdit: (Purchase) -> Unit, onDelete: () -> Unit) {
    val m = { cents: Long -> Money.format(cents / 100.0) }
    val k = p.numberIn(now)
    val state = when {
        k != null -> tr("Installment {k} of {n} this month", "k" to k, "n" to p.count)
        p.firstMonth > now -> tr("Starts in {month}", "month" to monthName(p.firstMonth))
        else -> tr("Finished in {month}", "month" to monthName(p.lastMonth))
    }
    val left = p.leftFrom(now)
    Column(Modifier.fillMaxWidth().clickable { onEdit(p) }.padding(vertical = 4.dp).testTag("purchase")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleMedium)
                Text(tr("{c} a month", "c" to m(p.cuotaCents)) + " · " + state, style = MaterialTheme.typography.bodyMedium)
                if (left > 0) Text(
                    (if (left == 1) tr("1 installment left") else tr("{n} installments left", "n" to left)) + ": " + m(p.cuotaCents * left),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val name = tr("Delete {what}", "what" to p.name)
            TextButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("delete").semantics { contentDescription = name }, contentPadding = PaddingValues(0.dp)) { Text("✕") }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PurchaseDialog(d: Draft, onChange: (Draft) -> Unit, onClose: () -> Unit, onSave: (Purchase) -> Boolean) {
    val dc = remember { Money.decimalComma() }
    var tried by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val name = cleanName(d.name)
    val cuota = Money.parse(d.cuota, dc)?.takeIf { it > 0 && Money.cents(it) <= Purchases.MAX_CENTS }
    val count = d.count.trim().toIntOrNull()?.takeIf { it in 1..Calc.MAX_COUNT }
    val nameError = if (tried && name.isEmpty()) tr("Write what you bought") else null
    val cuotaError = if ((tried || d.cuota.isNotBlank()) && cuota == null) tr("Write an amount, like {x}", "x" to Money.format(25_000.0)) else null
    val countError = if ((tried || d.count.isNotBlank()) && count == null) tr("Write how many installments, from 1 to {max}", "max" to Calc.MAX_COUNT) else null
    val typed = d.name.isNotBlank() || d.cuota.isNotBlank()
    AlertDialog(
        onDismissRequest = onClose,
        // a tap beside the dialog never throws typed words away (APP-RULES 148)
        properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = !typed),
        confirmButton = {
            TextButton(onClick = {
                tried = true
                if (name.isEmpty() || cuota == null || count == null) return@TextButton
                failed = !onSave(Purchase(d.id, name, Money.cents(cuota), count, d.first))
            }, modifier = Modifier.testTag("save")) { Text(tr("Save")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("Cancel")) } },
        title = { Text(if (d.id == 0L) tr("Add a purchase in installments") else tr("Edit the purchase")) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(d.name, { onChange(d.copy(name = it.take(80))) }, singleLine = true, label = { Text(tr("What you bought")) },
                    isError = nameError != null, modifier = Modifier.fillMaxWidth().testTag("name"))
                FieldError(nameError, "nameError")
                OutlinedTextField(d.cuota, { onChange(d.copy(cuota = it.take(20))) }, singleLine = true, label = { Text(tr("Each installment")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = cuotaError != null, modifier = Modifier.fillMaxWidth().testTag("purchaseCuota"))
                FieldError(cuotaError, "purchaseCuotaError")
                OutlinedTextField(d.count, { onChange(d.copy(count = it.filter(Char::isDigit).take(3))) }, singleLine = true, label = { Text(tr("How many installments")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = countError != null, modifier = Modifier.fillMaxWidth().testTag("purchaseCount"))
                FieldError(countError, "purchaseCountError")
                Text(tr("Month of the first installment"), style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val prev = tr("Previous month")
                    val next = tr("Next month")
                    TextButton(onClick = { if (d.first - 1 in Months.RANGE) onChange(d.copy(first = d.first - 1)) }, modifier = Modifier.size(48.dp).testTag("prevMonth").semantics { contentDescription = prev },
                        contentPadding = PaddingValues(0.dp)) { Text("‹", style = MaterialTheme.typography.titleLarge) }
                    Text(monthName(d.first), Modifier.weight(1f).testTag("firstMonth"), style = MaterialTheme.typography.bodyLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    TextButton(onClick = { if (d.first + 1 in Months.RANGE) onChange(d.copy(first = d.first + 1)) }, modifier = Modifier.size(48.dp).testTag("nextMonth").semantics { contentDescription = next },
                        contentPadding = PaddingValues(0.dp)) { Text("›", style = MaterialTheme.typography.titleLarge) }
                }
                Text(tr("Already paying it? Pick the month of the first installment and the app counts which one you're on."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (failed) Text(tr("Couldn't save it: the phone may be full."), color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("saveError"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackDialog(env: Env, onSent: () -> Unit, onClose: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf("bug") }
    var message by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var include by rememberSaveable { mutableStateOf(true) }
    var preview by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val details = remember { Feedback.details(env.purchases) }
    val body = Feedback.json(kind, message, email, env.version, if (include) details else null)
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose,
        // a tap beside the dialog never throws a typed message away (APP-RULES 174)
        properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = message.isBlank()),
        confirmButton = {
            TextButton(enabled = !sending, modifier = Modifier.testTag("feedbackSend"), onClick = {
                if (message.isBlank()) { error = tr("Write a few words first."); return@TextButton }
                sending = true; error = ""
                scope.launch {
                    val problem = withContext(Dispatchers.IO) { Feedback.send(body, env.version) }
                    sending = false
                    if (problem == null) onSent() else error = problem
                }
            }) { Text(if (sending) tr("Sending…") else tr("Send")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("Cancel")) } },
        title = { Text(tr("Send feedback")) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("It goes to the person who makes this app. Thanks for helping!"), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((k, label) in Feedback.kinds) FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(tr(label)) }, modifier = Modifier.testTag("feedbackKind-$k"))
                }
                OutlinedTextField(message, { message = it.take(4000) }, label = { Text(tr("Your message")) }, placeholder = { Text(tr("What happened, or what would make it better?")) }, minLines = 4, modifier = Modifier.fillMaxWidth().testTag("feedbackMessage"))
                OutlinedTextField(email, { email = it.take(254) }, label = { Text(tr("Your email, if you'd like an answer (optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("feedbackEmail"))
                ToggleRow(tr("Include technical details"), include, "feedbackDetails", checkbox = true) { include = it }
                Text(tr("App version, system, and how many purchases are listed. Never their names or amounts."), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { preview = !preview }, modifier = Modifier.testTag("feedbackSee")) { Text(if (preview) tr("Hide what's sent") else tr("See what's sent")) }
                if (preview) Text(body, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("feedbackPreview"))
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("feedbackError"))
                Spacer(Modifier.size(1.dp))
            }
        },
    )
}
