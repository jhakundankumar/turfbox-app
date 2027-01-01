package com.example.data.engine

import java.text.Normalizer

enum class MateStatus { SAVED, NEW, CHECK }

/** A player from a message. [text] is the name in the message, [name] the name that will play. */
data class Mate(val text: String, val name: String, val status: MateStatus, val maybe: List<String> = emptyList())

/** One team from a message. The first player is the captain; [captain] is false when the message named none. */
data class TextTeam(val name: String, val captain: Boolean, val mates: List<Mate>)

/**
 * Teams from a WhatsApp message.
 * The same rules are in the web app (readTeams and similar in app/engine.js). Change both together.
 */
object TeamText {
    // No class may start with a colon ("[:"): Android reads that as a named class. Java on a computer does not.
    data class Team(val name: String, val players: List<String>, val captain: Boolean)
    data class Result(val teams: List<Team>, val skipped: List<String>)

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    private val INFO = rx("""^(venue|time|date|day|ground|turf|overs?|toss|fees?|note|umpire|place|location|address|match|payment|contribution)\b""")
    private val CAPTAIN = rx("""^(c|cap|capt|captain|skipper)$""")
    private val ROLE = rx("""^(c|cap|capt|captain|skipper|vc|vice|vice captain|wk|keeper|wicket ?keeper|(?:not |un)?paid|pending|confirmed?|late|guest|maybe|tentative)$""")
    private val NOT_TEAM = rx("""^(players?|list|names?|available|reserves?|extras?|subs?|substitutes?|stand ?by|waiting|balls?|stumps?|equipment)\b""")

    private val ROLE_SPLIT = Regex("""\s*[&,/+]\s*""")
    private val PICTURES = Regex("""[\x{1F000}-\x{1FAFF}\x{2190}-\x{21FF}\x{2300}-\x{23FF}\x{24C2}\x{25AA}\x{25AB}\x{25B6}\x{25C0}\x{25FB}-\x{25FE}\x{2600}-\x{27BF}\x{2B00}-\x{2BFF}\x{A9}\x{AE}\x{203C}\x{2049}\x{2122}\x{2139}\x{FE0F}\x{200D}|@~*_]""")
    private val BRACKETS = Regex("""[(\[]([^)\]]*)[)\]]""")
    private val TAIL = rx("""\s*[\-–:,]\s*([a-z ]+)$""")
    private val TAIL_CAPTAIN = rx("""\s+(captain|capt)\s*$""")
    private val SPACES = Regex("""\s+""")
    private val EDGES = Regex("""^[\s.,:;–\-]+|[\s.,:;–\-]+$""")

    private val HIDDEN = Regex("""[\x{200B}\x{200E}\x{200F}\x{2060}\x{202A}-\x{202E}\x{2066}-\x{2069}\x{FEFF}]""")
    private val HARD_SPACE = Regex("""[\x{A0}\x{202F}]""")
    private val SENDER_IOS = Regex("""^\s*\[[^\]]*\d[.:]\d[^\]]*\]\s*[^:]{1,40}:\s*""")
    private val SENDER_ANDROID = rx("""^\s*\d{1,2}[/.]\d{1,2}[/.]\d{2,4},?\s+\d{1,2}[.:]\d{2}(?:[.:]\d{2})?\s*(?:[ap]\.?m\.?)?\s*-\s*[^:]{1,40}:\s*""")
    private val KEYCAPS = Regex("""(?:\d\x{FE0F}?\x{20E3})+""")
    private val TEN = Regex("""\x{1F51F}""")
    private val BOLD = Regex("""([*_~])(\S(?:.*?\S)?)\1""")

    private val NUMBERED = Regex("""^(\d{1,2})\s*[.):\]–\-]*\s*([@~\x{A9}\x{1F451}]*\s*\p{L}.*)$""")
    private val BULLET = Regex("""^[\-•*▪●○–—>·➤\x{2705}\x{1F3CF}]+\x{FE0F}?\s*([@~]*\p{L}.*)$""")
    private val NOT_ITEM = rx("""^\d{1,2}\s*(overs?|[ap]m|players?|balls?|rs|runs?)\b""")
    private val COUNT = rx("""\s*[\-(\[]?\s*\d{1,2}\s*players?\s*[)\]]?\W*$|\s*[(\[]\d{1,2}[)\]]\W*$""")
    private val TEAM_FIRST = rx("""^(team|squad)\b""")
    private val TEAM_LAST = rx("""\b(team|squad|xi)\W*$""")
    private val LETTER = Regex("""\p{L}""")
    private val DIGIT = Regex("""\d""")
    private val COMMA = Regex("""\s*[,;]\s*(?![^()]*\))""") // not the comma in "(wk, vc)"
    private val INLINE = Regex("""^([^,]{1,40}?)\s*[–:\-]\s*([^,]+,.+)$""")
    private val CAPTAIN_LINE = rx("""^(?:captain|capt|skipper)\s*[–:\-]\s*(.+)$""")
    private val EMPTY_PLACE = Regex("""^\d{1,2}\s*[.):\]\-]*$""")

    private class Item(val no: Int, val text: String)
    private class Draft(val name: String) {
        var players = mutableListOf<String>()
        var captain = false
    }

    fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)

    /** "Mrunal (captain)" gives "Mrunal" and true. */
    private fun person(raw: String): Pair<String, Boolean> {
        var captain = raw.contains("\u00A9") || raw.contains("\uD83D\uDC51")
        fun role(t: String): Boolean {
            val parts = t.trim().split(ROLE_SPLIT).map { it.trim() }
            if (!parts.all { ROLE.containsMatchIn(it) }) return false
            if (parts.any { CAPTAIN.containsMatchIn(it) }) captain = true
            return true
        }
        var name = PICTURES.replace(raw, "")
        name = BRACKETS.replace(name) { m -> if (m.groupValues[1].isBlank() || role(m.groupValues[1])) "" else m.value }
        name = TAIL.replace(name) { m -> if (role(m.groupValues[1])) "" else m.value }
        name = TAIL_CAPTAIN.replace(name) { captain = true; "" }
        return EDGES.replace(SPACES.replace(name, " "), "").take(40).trim() to captain
    }

    /** "Sam (c)" typed in a list makes Sam the captain: first in the list, without the note. */
    fun withCaptain(names: List<String>): List<String> {
        val people = names.map { it to person(it) }
        val clean = people.map { (raw, p) -> if (p.second && p.first.isNotEmpty()) p.first else raw }
        val at = people.indexOfFirst { it.second.second }
        return if (at > 0) listOf(clean[at]) + clean.filterIndexed { n, _ -> n != at } else clean
    }

    private fun item(line: String): Item? {
        val m = NUMBERED.find(line)
        if (m != null) return if (NOT_ITEM.containsMatchIn(line)) null else Item(m.groupValues[1].toInt(), m.groupValues[2])
        return BULLET.find(line)?.let { Item(0, it.groupValues[1]) }
    }

    private fun words(line: String) = line.split(SPACES).size
    private fun plain(line: String) =
        LETTER.containsMatchIn(line) && !DIGIT.containsMatchIn(line) && words(line) <= 3 && !INFO.containsMatchIn(line)
    private fun uncount(line: String) = COUNT.replace(line, "") // "Lions (8)"
    private fun titled(line: String) = !INFO.containsMatchIn(line) && words(line) <= 6 &&
        (TEAM_FIRST.containsMatchIn(line) || TEAM_LAST.containsMatchIn(uncount(line)) || line.endsWith(":"))

    /** The captain is first in each team. `skipped` has the lines that were not understood, so the screen can show them. */
    fun read(text: String): Result {
        val lines = text.lines().map { raw ->
            var l = HARD_SPACE.replace(HIDDEN.replace(raw, ""), " ")
            l = SENDER_ANDROID.replace(SENDER_IOS.replace(l, ""), "")
            l = KEYCAPS.replace(l) { m -> m.value.filter { it in '0'..'9' } + ". " }
            BOLD.replace(TEN.replace(l, "10. ")) { m -> m.groupValues[2] }.trim()
        }
        val numbered = lines.any { item(it) != null }
        val headed = lines.any { item(it) == null && titled(it) }
        val teams = mutableListOf<Draft>()
        val skipped = mutableListOf<String>()
        var team: Draft? = null

        fun start(name: String): Draft = Draft(name).also { teams.add(it); team = it }
        fun title(line: String) = person(uncount(line)).first
        fun add(raw: String) = raw.split(COMMA).forEach { part ->
            val (name, captain) = person(part)
            if (!LETTER.containsMatchIn(name)) return@forEach
            val t = team ?: start("")
            if (captain && !t.captain) {
                t.captain = true
                t.players.add(0, name)
            } else t.players.add(name)
        }

        lines.forEachIndexed { n, l ->
            val now = team
            val started = now != null && now.players.isNotEmpty()
            val gap = n == 0 || lines[n - 1].isEmpty()
            if (l.isEmpty()) {
                if (!numbered && !headed && started) team = null
                return@forEachIndexed
            }
            val entry = item(l)
            if (entry != null) {
                if (entry.no == 1 && started) start("")
                add(entry.text)
                return@forEachIndexed
            }
            val cap = CAPTAIN_LINE.find(l)
            val inline = INLINE.find(l)
            val nextItem = lines.drop(n + 1).firstOrNull { x -> x.isNotEmpty() }?.let { x -> item(x) }
            when {
                cap != null && now != null -> {
                    val name = person(cap.groupValues[1]).first
                    now.players = (listOf(name) + now.players.filter { x -> !same(x, name) }).toMutableList()
                    now.captain = true
                }
                inline != null && cap == null && !INFO.containsMatchIn(l) -> {
                    start(title(inline.groupValues[1]))
                    add(inline.groupValues[2])
                }
                titled(l) -> start(title(l))
                numbered && nextItem != null && words(l) <= 4 && !DIGIT.containsMatchIn(l) && (nextItem.no == 1 || gap) -> start(title(l))
                EMPTY_PLACE.containsMatchIn(l) -> Unit // an empty place in the list
                (now != null || !headed) && l.split(",").all { x -> plain(x.trim()) } && (!numbered || !gap) -> add(l)
                else -> skipped.add(l)
            }
        }

        // A corrected list pasted below the old one replaces it
        val found = teams.filterIndexed { n, t ->
            t.players.isNotEmpty() && !(t.name.isNotEmpty() && teams.drop(n + 1).any { it.players.isNotEmpty() && same(it.name, t.name) })
        }
        val (other, real) = found.partition { found.size > 2 && NOT_TEAM.containsMatchIn(it.name) }
        return Result(real.map { Team(it.name, it.players.toList(), it.captain) }, skipped + other.map { it.name })
    }

    private val MARKS = Regex("""[^\p{L}\p{N} ]""")
    private fun bare(s: String) =
        SPACES.replace(MARKS.replace(Normalizer.normalize(s.lowercase(), Normalizer.Form.NFKD), ""), " ").trim()

    private fun distance(a: String, b: String): Int {
        var row = List(b.length + 1) { it }
        for (i in 1..a.length) {
            val now = mutableListOf(i)
            for (j in 1..b.length) now.add(minOf(now[j - 1] + 1, row[j] + 1, row[j - 1] + if (a[i - 1] != b[j - 1]) 1 else 0))
            row = now
        }
        return row[b.length]
    }

    /** Saved names that may be the same person: "Krushan" and "Krushna". Only a question, never joined without asking. */
    fun similar(name: String, saved: List<String>): List<String> {
        val a = bare(name)
        val far = minOf(2, (a.length - 1) / 3)
        fun score(s: String): Int {
            val b = bare(s)
            if (a.isEmpty() || b.isEmpty()) return 9
            if (a.replace(" ", "") == b.replace(" ", "")) return 0
            val x = a.split(" ")
            val y = b.split(" ")
            if ((x.size == 1 || y.size == 1) && x[0] == y[0]) return 1
            val d = if (a[0] == b[0]) distance(a, b) else 9
            return if (d <= far) 1 + d else 9
        }
        return saved.map { score(it) to it }.filter { it.first < 9 }.sortedBy { it.first }.take(3).map { it.second }
    }

    // ---- The list that the user checks ----

    private val DUMMY = Regex("""^((Striker|Royal) \d+|Player [AB]\d+)$""")
    fun isDummy(name: String) = DUMMY.containsMatchIn(name.trim())

    /** The first two teams, each player matched to a [saved] name. [nick] gives the saved name the user chose before for a name. */
    fun match(teams: List<Team>, saved: List<String>, nick: (String) -> String?): List<TextTeam> {
        fun find(n: String) = saved.firstOrNull { same(it, n) } ?: nick(n)?.let { k -> saved.firstOrNull { same(it, k) } }
        val two = teams.take(2)
        val used = two.flatMap { t -> t.players.mapNotNull { find(it) } }
        var names = two.mapIndexed { n, t -> t.name.ifBlank { "Team ${"AB"[n]}" } }
        if (names.size == 2 && same(names[0], names[1])) names = listOf("Team A", "Team B")
        return two.mapIndexed { n, t ->
            TextTeam(names[n], t.captain, t.players.map { text ->
                val name = find(text)
                val maybe = if (name != null) emptyList() else similar(text, saved.filter { it !in used })
                val status = if (name != null) MateStatus.SAVED else if (maybe.isNotEmpty()) MateStatus.CHECK else MateStatus.NEW
                Mate(text, name ?: text, status, maybe)
            })
        }
    }

    /** Changes one team of the list. */
    fun change(list: List<TextTeam>, side: Int, edit: (TextTeam) -> TextTeam) = list.mapIndexed { n, t -> if (n == side) edit(t) else t }

    fun drop(list: List<TextTeam>, side: Int, at: Int) = change(list, side) { t ->
        t.copy(captain = t.captain && at != 0, mates = t.mates.filterIndexed { n, _ -> n != at })
    }

    fun move(list: List<TextTeam>, side: Int, at: Int): List<TextTeam> {
        val mate = list[side].mates[at]
        return change(drop(list, side, at), 1 - side) { it.copy(mates = it.mates + mate) }
    }

    fun makeCaptain(list: List<TextTeam>, side: Int, at: Int) = change(list, side) { t ->
        t.copy(captain = true, mates = listOf(t.mates[at]) + t.mates.filterIndexed { n, _ -> n != at })
    }

    /** Things to look at. The match can still start. */
    fun notes(list: List<TextTeam>): List<String> {
        val (a, b) = list
        val both = a.mates.map { it.name }.filter { n -> b.mates.any { same(it.name, n) } }
        return buildList {
            if (a.mates.size != b.mates.size) add("Teams are not equal: ${a.name} has ${a.mates.size}, ${b.name} has ${b.mates.size}.")
            if (both.isNotEmpty()) add("${both.joinToString(", ")} ${if (both.size == 1) "is" else "are"} in both teams.")
            list.forEach { t -> if (!t.captain && t.mates.isNotEmpty()) add("No captain given for ${t.name}, so ${t.mates[0].name} is captain.") }
        }
    }

    /** What must be fixed before the match can be made, or null. */
    fun problem(list: List<TextTeam>): String? {
        for (t in list) {
            val twice = t.mates.filterIndexed { n, m -> t.mates.take(n).any { same(it.name, m.name) } }.firstOrNull()
            if (twice != null) return "${twice.name} is in ${t.name} twice. Tap one and remove it."
            if (t.mates.size < 2) return "${t.name} needs at least 2 players"
            if (t.mates.size > 15) return "${t.name} has ${t.mates.size} players. A team can have 15 at most."
        }
        return null
    }
}
