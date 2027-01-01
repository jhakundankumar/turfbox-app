package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.InningsState
import com.example.ui.theme.Icon
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.ProCardShape
import com.example.ui.theme.ProSpace
import com.example.ui.theme.ProType
import com.example.ui.theme.Text
import com.example.ui.theme.pro
import com.example.ui.theme.proEdge
import java.util.Locale

// Building blocks of the Pro theme. Only call these from a Pro branch.

@Composable
fun ProSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, color = pro.textPrimary, style = ProType.headline)
}

@Composable
fun ProCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = ProCardShape, color = pro.surfaceSecondary, contentColor = pro.textPrimary, border = proEdge()) {
        Column(content = content)
    }
}

@Composable
fun ProDivider() = HorizontalDivider(Modifier.padding(horizontal = ProSpace.m), color = pro.border)

/** One line in a grouped card: optional icon, title and subtitle, optional value, chevron. */
@Composable
fun ProRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null
) {
    val t = pro
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = ProSpace.m, vertical = ProSpace.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProSpace.m)
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(24.dp), t.textSecondary)
        Column(Modifier.weight(1f)) {
            Text(title, color = t.textPrimary, style = ProType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, color = t.textSecondary, style = ProType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) Text(value, color = t.textPrimary, style = ProType.bodyStrong, maxLines = 1)
        Icon(LucideIcons.ChevronRight, null, Modifier.size(24.dp), t.textSecondary)
    }
}

/** Dot plus words, so the state is never shown by colour alone. */
@Composable
fun ProStatus(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, color = color, style = ProType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ProTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    tagPrefix: String,
    scrollable: Boolean,
    modifier: Modifier = Modifier
) {
    val t = pro
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(ProSpace.s)
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .then(if (scrollable) Modifier else Modifier.weight(1f))
                    .clip(ProCardShape)
                    .background(if (selected) t.accent else t.surfaceSecondary)
                    .then(proEdge()?.takeIf { !selected }?.let { Modifier.border(it, ProCardShape) } ?: Modifier)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelectTab(idx) })
                    .heightIn(min = 48.dp)
                    .padding(horizontal = ProSpace.m)
                    .testTag("${tagPrefix}_${label.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected) t.accentForeground else t.textPrimary,
                    style = ProType.bodyStrong, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Collapsed section with a full-width header row. */
@Composable
fun ProExpander(title: String, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
        ProCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = !open }
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = ProSpace.m),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, Modifier.weight(1f), color = pro.textPrimary, style = ProType.bodyStrong)
                Icon(if (open) LucideIcons.ChevronUp else LucideIcons.ChevronDown, null, Modifier.size(24.dp), pro.textSecondary)
            }
        }
        if (open) content()
    }
}

// ---- Scorecard tables ---------------------------------------------------

@Composable
private fun Cell(text: String, width: Dp, color: Color, strong: Boolean = false) {
    // Columns grow with the phone's font size, up to 1.3x, so numbers are not cut.
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
    Text(
        text, Modifier.width(width * scale), color = color, textAlign = TextAlign.End,
        style = if (strong) ProType.bodyStrong else ProType.body, maxLines = 1, softWrap = false
    )
}

@Composable
private fun TableHead(first: String, cells: List<Pair<String, Dp>>) {
    Row(Modifier.fillMaxWidth().padding(horizontal = ProSpace.m, vertical = ProSpace.s), verticalAlignment = Alignment.CenterVertically) {
        Text(first, Modifier.weight(1f), color = pro.textSecondary, style = ProType.caption)
        val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
        cells.forEach { (label, width) ->
            Text(label, Modifier.width(width * scale), color = pro.textSecondary, textAlign = TextAlign.End, style = ProType.caption, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun EmptyLine(text: String) =
    Text(text, Modifier.padding(ProSpace.m), color = pro.textSecondary, style = ProType.body)

@Composable
fun ProInningsTables(innings: InningsState, modifier: Modifier = Modifier, battingCaptain: String = "", bowlingCaptain: String = "") {
    val t = pro
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ProSpace.l)) {
        Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            ProSectionTitle("Batting")
            ProCard {
                TableHead("Batter", listOf("R" to 32.dp, "B" to 32.dp, "4s" to 28.dp, "6s" to 28.dp, "SR" to 40.dp))
                val batted = innings.batters.filter { it.didBat }
                if (batted.isEmpty()) EmptyLine("No deliveries bowled yet")
                batted.forEach { b ->
                    ProDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = ProSpace.m, vertical = ProSpace.s),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                withC(b.name, battingCaptain) + if (b.isOut) "" else "*", color = t.textPrimary, style = ProType.bodyStrong,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                b.dismissalText, color = t.textSecondary, style = ProType.caption,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Cell("${b.runs}", 32.dp, t.textPrimary, strong = true)
                        Cell("${b.ballsFaced}", 32.dp, t.textSecondary)
                        Cell("${b.fours}", 28.dp, t.textSecondary)
                        Cell("${b.sixes}", 28.dp, t.textSecondary)
                        Cell(String.format(Locale.US, "%.0f", b.strikeRate), 40.dp, t.textSecondary)
                    }
                }
                ProDivider()
                val e = innings.extras
                Row(Modifier.fillMaxWidth().padding(horizontal = ProSpace.m, vertical = ProSpace.s)) {
                    Column(Modifier.weight(1f)) {
                        Text("Extras", color = t.textPrimary, style = ProType.body)
                        Text(
                            "wd ${e.wides}, nb ${e.noBalls}, b ${e.byes}, lb ${e.legByes}" + if (e.penalties != 0) ", pen ${e.penalties}" else "",
                            color = t.textSecondary, style = ProType.caption
                        )
                    }
                    Text("${e.total}", color = t.textPrimary, style = ProType.bodyStrong)
                }
                ProDivider()
                Row(Modifier.fillMaxWidth().padding(ProSpace.m), verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", Modifier.weight(1f), color = t.textPrimary, style = ProType.bodyStrong)
                    Text("${innings.totalRuns}/${innings.wickets}", color = t.textPrimary, style = ProType.headline)
                    Text("  ${innings.oversFormatted} overs", color = t.textSecondary, style = ProType.caption)
                }
                val waiting = innings.batters.filter { !it.didBat }
                if (waiting.isNotEmpty()) {
                    ProDivider()
                    Text(
                        "Yet to bat: ${waiting.joinToString(", ") { withC(it.name, battingCaptain) }}",
                        Modifier.padding(ProSpace.m), color = t.textSecondary, style = ProType.caption
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            ProSectionTitle("Bowling")
            ProCard {
                TableHead("Bowler", listOf("O" to 36.dp, "R" to 36.dp, "W" to 32.dp, "Econ" to 48.dp))
                if (innings.bowlers.isEmpty()) EmptyLine("No overs recorded yet")
                innings.bowlers.forEach { b ->
                    ProDivider()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = ProSpace.m, vertical = ProSpace.s),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            withC(b.name, bowlingCaptain), Modifier.weight(1f), color = t.textPrimary, style = ProType.bodyStrong,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Cell(b.oversFormatted, 36.dp, t.textSecondary)
                        Cell("${b.runsConceded}", 36.dp, t.textSecondary)
                        Cell("${b.wickets}", 32.dp, t.textPrimary, strong = true)
                        Cell(String.format(Locale.US, "%.2f", b.economyRate), 48.dp, t.textSecondary)
                    }
                }
            }
        }

        if (innings.fallOfWickets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
                ProSectionTitle("Fall of wickets")
                ProCard {
                    innings.fallOfWickets.forEachIndexed { i, w ->
                        if (i > 0) ProDivider()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = ProSpace.m, vertical = ProSpace.s)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Wicket ${w.wicketNumber}, ${w.batterName}, at ${w.scoreAtFall} in over ${w.overFormatted}"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                w.batterName, Modifier.weight(1f), color = t.textPrimary, style = ProType.body,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text("${w.scoreAtFall}/${w.wicketNumber}", color = t.textPrimary, style = ProType.bodyStrong)
                            Cell(w.overFormatted, 48.dp, t.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
