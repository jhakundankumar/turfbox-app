package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.data.engine.TeamText
import com.example.data.engine.TextTeam
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class MatchSetupState(
    val matchType: String = "Box Cricket", // Box Cricket, Normal
    val matchTitle: String = "",
    val teamAName: String = "Turf Strikers",
    val teamBName: String = "Box Royals",
    val playersPerTeam: Int = 6,
    val playersInput: String = "6",
    val totalOvers: Int = 6,
    val oversInput: String = "6",
    val teamAPlayers: List<String> = List(6) { "Striker ${it + 1}" },
    val teamBPlayers: List<String> = List(6) { "Royal ${it + 1}" },
    val tossWinner: String = "A",
    val tossDecision: String = "BAT",
    val lastManStanding: Boolean = true,
    val masterOversCount: Int = 0, // 0 = not selected, 1 or 2
    val masterOversInput: String = "0",
    val masterOverRunMultiplier: Int = 2, // Fixed 2X multiplier
    val masterOverWicketDeductionInput: String = "10", // 0..50 (applied as -N)
    val masterOverWicketDeduction: Int = 10,
    val masterOverDoubleExtras: Boolean = true,
    val allowRetire: Boolean = true,
    val wideRunValue: Int = 1,
    val noBallRunValue: Int = 1,
    val reballOnWide: Boolean = true,
    val reballOnNoBall: Boolean = true,
    val wicketPenaltyRuns: Int = 0,
    val opener1: String = "",
    val opener2: String = "",
    val openingBowler: String = "",
    val venue: String = "Box Cricket Turf",
    val ballType: String = "Tennis Ball",
    val groundSize: String = "Small (Indoor)",
    val lastCoinFlipLabel: String? = null
) {
    val battingFirstTeamName: String
        get() = if (isTeamABattingFirst) teamAName else teamBName

    val bowlingFirstTeamName: String
        get() = if (isTeamABattingFirst) teamBName else teamAName

    val isTeamABattingFirst: Boolean
        get() = (tossWinner == "A" && tossDecision == "BAT") ||
            (tossWinner == "B" && tossDecision == "BOWL")

    val battingFirstRoster: List<String>
        get() = if (isTeamABattingFirst) teamAPlayers else teamBPlayers

    val bowlingFirstRoster: List<String>
        get() = if (isTeamABattingFirst) teamBPlayers else teamAPlayers
}

/** A saved squad in playing order: the captain first, because the first player captains the match. */
fun captainFirst(team: SavedTeamEntity): List<String> =
    RosterSerializer.deserialize(team.playersSerialized)
        .distinctBy { it.lowercase() }
        .sortedByDescending { it.equals(team.captainName.trim(), ignoreCase = true) }

class SetupViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MatchSetupState())
    val state: StateFlow<MatchSetupState> = _state.asStateFlow()

    val savedProfiles: StateFlow<List<PlayerProfileEntity>> = repository.observeAllProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedTeams: StateFlow<List<SavedTeamEntity>> = repository.observeSavedTeams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerStats: StateFlow<List<com.example.data.model.PlayerCareerStats>> = repository.observePlayerCareerStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---- Match from a WhatsApp message ----

    private val _messageText = MutableStateFlow("")
    val messageText: StateFlow<String> = _messageText.asStateFlow()

    private val _textTeams = MutableStateFlow<List<TextTeam>?>(null)
    /** The two teams from the message while the user checks them. Null until "Check teams". */
    val textTeams: StateFlow<List<TextTeam>?> = _textTeams.asStateFlow()

    /** Every name this phone knows. Stats are kept by name, so names in saved teams and old matches count too. */
    val knownNames: StateFlow<List<String>> = combine(
        repository.observeAllProfiles(), repository.observeSavedTeams(), repository.observeAllMatchSnapshots()
    ) { profiles, teams, matches ->
        (profiles.map { it.name.trim() } +
            teams.flatMap { RosterSerializer.deserialize(it.playersSerialized) } +
            matches.flatMap { RosterSerializer.deserialize(it.match.teamAPlayersSerialized) + RosterSerializer.deserialize(it.match.teamBPlayersSerialized) })
            .filter { it.isNotEmpty() && !TeamText.isDummy(it) }
            .distinctBy { it.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setMessageText(text: String) {
        _messageText.value = text
    }

    fun setTextTeams(teams: List<TextTeam>?) {
        _textTeams.value = teams
    }

    /** Puts the checked teams into the match setup. The squads may have different sizes. */
    fun useTextTeams() {
        val (a, b) = _textTeams.value ?: return
        val size = maxOf(a.mates.size, b.mates.size).coerceIn(2, 15)
        _state.update { cur ->
            syncOpeners(
                cur.copy(
                    teamAName = a.name,
                    teamBName = b.name,
                    playersPerTeam = size,
                    playersInput = size.toString(),
                    teamAPlayers = a.mates.map { it.name },
                    teamBPlayers = b.mates.map { it.name }
                )
            )
        }
    }

    /** New players from a message are saved once, when the match is made. Saved ones are left as they are. */
    private suspend fun saveNewPlayers(names: List<String>) {
        val have = repository.observeAllProfiles().first().map { it.name.trim().lowercase() }.toMutableSet()
        names.map { it.trim() }
            .filter { it.isNotEmpty() && !TeamText.isDummy(it) && have.add(it.lowercase()) }
            .forEach { repository.savePlayerProfile(PlayerProfileEntity(name = it)) }
    }

    /** Splits [players] into two fair teams and loads them as Team A and Team B. */
    fun autoSplit(players: List<String>) {
        val byName = careerStats.value.associateBy { it.profile.name.trim().lowercase() }
        val ratings = players.associateWith { com.example.data.engine.FairTeams.rating(byName[it.trim().lowercase()]) }
        val (a, b) = com.example.data.engine.FairTeams.split(players, ratings)
        if (a.size < 2 || b.size < 2) return
        val size = maxOf(a.size, b.size)
        _state.update { cur ->
            syncOpeners(
                cur.copy(
                    playersPerTeam = size,
                    playersInput = size.toString(),
                    teamAPlayers = resizeRoster(a, size, "Striker"),
                    teamBPlayers = resizeRoster(b, size, "Royal")
                )
            )
        }
    }

    fun updateMatchType(type: String) {
        _state.update {
            it.copy(
                matchType = type,
                lastManStanding = if (type == "Box Cricket") true else it.lastManStanding
            )
        }
    }

    fun updateMatchTitle(title: String) {
        _state.update { it.copy(matchTitle = title) }
    }

    fun updateTeamAName(name: String) {
        _state.update { it.copy(teamAName = name) }
    }

    fun updateTeamBName(name: String) {
        _state.update { it.copy(teamBName = name) }
    }

    fun updateVenue(venue: String) {
        _state.update { it.copy(venue = venue) }
    }

    fun updateBallType(ballType: String) {
        _state.update { it.copy(ballType = ballType) }
    }

    fun updateGroundSize(size: String) {
        _state.update { it.copy(groundSize = size) }
    }

    fun updateOversInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(2)
        val parsed = digitsOnly.toIntOrNull()
        _state.update { cur ->
            cur.copy(
                oversInput = digitsOnly,
                totalOvers = parsed?.coerceIn(1, 50) ?: cur.totalOvers
            )
        }
    }

    fun updatePlayersInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(2)
        val parsed = digitsOnly.toIntOrNull()
        _state.update { cur ->
            if (parsed != null && parsed in 2..15) {
                val newA = resizeRoster(cur.teamAPlayers, parsed, "Striker")
                val newB = resizeRoster(cur.teamBPlayers, parsed, "Royal")
                syncOpeners(
                    cur.copy(
                        playersInput = digitsOnly,
                        playersPerTeam = parsed,
                        teamAPlayers = newA,
                        teamBPlayers = newB
                    )
                )
            } else {
                cur.copy(playersInput = digitsOnly)
            }
        }
    }

    private var defaultsApplied = false

    /** Only the first call counts: turning the phone calls this again and must not cut the teams to the default size. */
    fun applyDefaultRules(overs: Int, players: Int, masterCount: Int, masterMultiplier: Int) {
        if (defaultsApplied) return
        defaultsApplied = true
        _state.update { cur ->
            val p = players.coerceIn(2, 15)
            val o = overs.coerceIn(1, 50)
            val mc = masterCount.coerceIn(0, 2)
            val newA = resizeRoster(cur.teamAPlayers, p, "Striker")
            val newB = resizeRoster(cur.teamBPlayers, p, "Royal")
            syncOpeners(
                cur.copy(
                    totalOvers = o,
                    oversInput = o.toString(),
                    playersPerTeam = p,
                    playersInput = p.toString(),
                    masterOversCount = mc,
                    masterOversInput = mc.toString(),
                    masterOverRunMultiplier = 2,
                    teamAPlayers = newA,
                    teamBPlayers = newB
                )
            )
        }
    }

    fun stepOvers(delta: Int) {
        _state.update { cur ->
            val next = (cur.totalOvers + delta).coerceIn(1, 50)
            cur.copy(totalOvers = next, oversInput = next.toString())
        }
    }

    fun stepPlayers(delta: Int) {
        _state.update { cur ->
            val next = (cur.playersPerTeam + delta).coerceIn(2, 15)
            val newA = resizeRoster(cur.teamAPlayers, next, "Striker")
            val newB = resizeRoster(cur.teamBPlayers, next, "Royal")
            syncOpeners(
                cur.copy(
                    playersPerTeam = next,
                    playersInput = next.toString(),
                    teamAPlayers = newA,
                    teamBPlayers = newB
                )
            )
        }
    }

    fun toggleMasterOverEnabled(enabled: Boolean) {
        _state.update { cur ->
            val nextCount = if (enabled) cur.masterOversCount.coerceAtLeast(1) else 0
            cur.copy(masterOversCount = nextCount, masterOversInput = nextCount.toString())
        }
    }

    fun stepWicketPenalty(delta: Int) {
        _state.update { cur ->
            val next = (cur.wicketPenaltyRuns + delta).coerceIn(-15, 0)
            cur.copy(wicketPenaltyRuns = next)
        }
    }

    fun addPlayerToTeam(isTeamA: Boolean, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        _state.update { cur ->
            val currentList = (if (isTeamA) cur.teamAPlayers else cur.teamBPlayers).toMutableList()
            val prefix = if (isTeamA) "Striker " else "Royal "
            val placeholderIdx = currentList.indexOfFirst { it.startsWith(prefix) }
            if (placeholderIdx >= 0) {
                currentList[placeholderIdx] = clean
                val next = if (isTeamA) cur.copy(teamAPlayers = currentList) else cur.copy(teamBPlayers = currentList)
                syncOpeners(next)
            } else if (currentList.size < 15) {
                currentList.add(clean)
                val newSize = maxOf(currentList.size, cur.playersPerTeam)
                // ponytail: teams can be unequal, so the other side is left as it is
                val otherList = if (isTeamA) cur.teamBPlayers else cur.teamAPlayers
                val next = if (isTeamA) {
                    cur.copy(playersPerTeam = newSize, playersInput = newSize.toString(), teamAPlayers = currentList, teamBPlayers = otherList)
                } else {
                    cur.copy(playersPerTeam = newSize, playersInput = newSize.toString(), teamAPlayers = otherList, teamBPlayers = currentList)
                }
                syncOpeners(next)
            } else cur
        }
    }

    fun updateTeamAPlayer(index: Int, name: String) {
        _state.update { cur ->
            val mutable = cur.teamAPlayers.toMutableList()
            if (index in mutable.indices) mutable[index] = name
            syncOpeners(cur.copy(teamAPlayers = mutable))
        }
    }

    fun updateTeamBPlayer(index: Int, name: String) {
        _state.update { cur ->
            val mutable = cur.teamBPlayers.toMutableList()
            if (index in mutable.indices) mutable[index] = name
            syncOpeners(cur.copy(teamBPlayers = mutable))
        }
    }

    /** Loads a saved team with the [playing] players only. A short squad stays short, with no dummy names. */
    fun importSavedTeam(isTeamA: Boolean, team: SavedTeamEntity, playing: List<String>) {
        _state.update { cur ->
            val prefix = if (isTeamA) "Striker" else "Royal"
            val sized = if (playing.size >= 2) playing.take(cur.playersPerTeam) else resizeRoster(playing, cur.playersPerTeam, prefix)
            val next = if (isTeamA) {
                cur.copy(teamAName = team.name, teamAPlayers = sized)
            } else {
                cur.copy(teamBName = team.name, teamBPlayers = sized)
            }
            syncOpeners(next)
        }
    }

    fun assignProfileToTeam(isTeamA: Boolean, profile: PlayerProfileEntity) {
        val slots = _state.value.let { if (isTeamA) it.teamAPlayers else it.teamBPlayers }
        if (slots.none { it.startsWith(if (isTeamA) "Striker " else "Royal ") }) {
            // No empty slot: add to the squad instead of replacing a real player
            if (slots.none { it.equals(profile.name, ignoreCase = true) }) addPlayerToTeam(isTeamA, profile.name)
            return
        }
        _state.update { cur ->
            val currentList = (if (isTeamA) cur.teamAPlayers else cur.teamBPlayers).toMutableList()
            if (currentList.any { it.equals(profile.name, ignoreCase = true) }) return@update cur
            val preferredIdx = (profile.battingPosition - 1).coerceIn(0, currentList.lastIndex)
            val prefix = if (isTeamA) "Striker " else "Royal "
            val targetIdx = if (currentList[preferredIdx].startsWith(prefix)) {
                preferredIdx
            } else {
                currentList.indexOfFirst { it.startsWith(prefix) }.takeIf { it >= 0 } ?: preferredIdx
            }
            currentList[targetIdx] = profile.name
            val next = if (isTeamA) cur.copy(teamAPlayers = currentList) else cur.copy(teamBPlayers = currentList)
            syncOpeners(next)
        }
    }

    fun updateToss(winner: String? = null, decision: String? = null) {
        _state.update { cur ->
            syncOpeners(
                cur.copy(
                    tossWinner = winner ?: cur.tossWinner,
                    tossDecision = decision ?: cur.tossDecision
                )
            )
        }
    }

    fun flipCoin() {
        val isHeads = Random.nextBoolean()
        val winner = if (isHeads) "A" else "B"
        val winnerName = if (winner == "A") _state.value.teamAName.ifBlank { "Team A" } else _state.value.teamBName.ifBlank { "Team B" }
        _state.update { cur ->
            syncOpeners(
                cur.copy(
                    tossWinner = winner,
                    lastCoinFlipLabel = "${if (isHeads) "HEADS" else "TAILS"} • $winnerName won the toss"
                )
            )
        }
    }

    fun toggleLastManStanding(enabled: Boolean) {
        _state.update { it.copy(lastManStanding = enabled) }
    }

    fun updateMasterOversInput(raw: String) {
        if (raw.isEmpty()) {
            _state.update { it.copy(masterOversInput = "", masterOversCount = 0) }
            return
        }
        val validDigit = raw.lastOrNull { it in '0'..'2' }
        if (validDigit != null) {
            val value = validDigit.digitToInt()
            _state.update {
                it.copy(
                    masterOversInput = value.toString(),
                    masterOversCount = value
                )
            }
        }
    }

    fun updateMasterOverMultiplier(multiplier: Int) {
        _state.update { it.copy(masterOverRunMultiplier = 2) }
    }

    fun updateMasterOverWicketDeductionInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(2)
        val parsed = digitsOnly.toIntOrNull()?.coerceIn(0, 50) ?: 0
        _state.update {
            it.copy(
                masterOverWicketDeductionInput = digitsOnly,
                masterOverWicketDeduction = parsed
            )
        }
    }

    fun toggleMasterOverDoubleExtras(enabled: Boolean) {
        _state.update { it.copy(masterOverDoubleExtras = enabled) }
    }

    fun toggleAllowRetire(enabled: Boolean) {
        _state.update { it.copy(allowRetire = enabled) }
    }

    fun toggleReballOnWide(enabled: Boolean) {
        _state.update { it.copy(reballOnWide = enabled) }
    }

    fun toggleReballOnNoBall(enabled: Boolean) {
        _state.update { it.copy(reballOnNoBall = enabled) }
    }

    fun updateWicketPenalty(penalty: Int) {
        _state.update { it.copy(wicketPenaltyRuns = penalty) }
    }

    fun selectOpener1(name: String) {
        _state.update { cur ->
            val nonStriker = if (cur.opener2 == name) "" else cur.opener2
            cur.copy(opener1 = name, opener2 = nonStriker)
        }
    }

    fun selectOpener2(name: String) {
        _state.update { cur ->
            val striker = if (cur.opener1 == name) "" else cur.opener1
            cur.copy(opener1 = striker, opener2 = name)
        }
    }

    fun selectOpeningBowler(name: String) {
        _state.update { it.copy(openingBowler = name) }
    }

    /** What to check before the start. The match can still start. */
    fun teamWarnings(cur: MatchSetupState): List<String> {
        val size = cur.playersInput.toIntOrNull()?.coerceIn(2, 15) ?: cur.playersPerTeam
        val keep = setOf(cur.opener1, cur.opener2, cur.openingBowler)
        fun side(list: List<String>, prefix: String) =
            dropPlaceholders(resizeRoster(list, size, prefix), prefix, keep).map { it.trim() }.filter { it.isNotEmpty() }
        val a = side(cur.teamAPlayers, "Striker")
        val b = side(cur.teamBPlayers, "Royal")
        val both = a.filter { name -> b.any { it.equals(name, ignoreCase = true) } }
        return buildList {
            if (a.size != b.size) add("Teams are not equal: ${cur.teamAName} has ${a.size}, ${cur.teamBName} has ${b.size}.")
            if (both.isNotEmpty()) add("${both.joinToString(", ")} ${if (both.size == 1) "is" else "are"} in both teams.")
        }
    }

    fun startMatch(schedule: Boolean = false, onMatchCreated: (Long) -> Unit) {
        val cur = _state.value
        val resolvedOvers = cur.oversInput.toIntOrNull()?.coerceIn(1, 50) ?: cur.totalOvers
        val resolvedPlayers = cur.playersInput.toIntOrNull()?.coerceIn(2, 15) ?: cur.playersPerTeam
        val resolvedMasterOvers = cur.masterOversInput.toIntOrNull()?.coerceIn(0, 2) ?: 0
        val resolvedWicketDeduction = cur.masterOverWicketDeductionInput.toIntOrNull()?.coerceIn(0, 50) ?: 0
        val keep = setOf(cur.opener1, cur.opener2, cur.openingBowler)
        val resizedA = dropPlaceholders(resizeRoster(cur.teamAPlayers, resolvedPlayers, "Striker"), "Striker", keep)
            .mapIndexed { idx, name -> name.trim().ifBlank { "Player A${idx + 1}" } }
        val resizedB = dropPlaceholders(resizeRoster(cur.teamBPlayers, resolvedPlayers, "Royal"), "Royal", keep)
            .mapIndexed { idx, name -> name.trim().ifBlank { "Player B${idx + 1}" } }
        val cleanState = syncOpeners(
            cur.copy(
                totalOvers = resolvedOvers,
                playersPerTeam = maxOf(resizedA.size, resizedB.size),
                masterOversCount = resolvedMasterOvers,
                masterOversInput = resolvedMasterOvers.toString(),
                masterOverWicketDeduction = resolvedWicketDeduction,
                masterOverWicketDeductionInput = resolvedWicketDeduction.toString(),
                teamAPlayers = resizedA,
                teamBPlayers = resizedB
            )
        )

        viewModelScope.launch {
            if (_textTeams.value != null) saveNewPlayers(cleanState.teamAPlayers + cleanState.teamBPlayers)
            val matchId = repository.createMatch(
                teamAName = cleanState.teamAName.ifBlank { "Turf Strikers" },
                teamBName = cleanState.teamBName.ifBlank { "Box Royals" },
                teamAPlayers = cleanState.teamAPlayers,
                teamBPlayers = cleanState.teamBPlayers,
                totalOvers = cleanState.totalOvers,
                playersPerTeam = cleanState.playersPerTeam,
                tossWinner = cleanState.tossWinner,
                tossDecision = cleanState.tossDecision,
                lastManStanding = cleanState.lastManStanding,
                wideRunValue = cleanState.wideRunValue,
                noBallRunValue = cleanState.noBallRunValue,
                reballOnWide = cleanState.reballOnWide,
                reballOnNoBall = cleanState.reballOnNoBall,
                wicketPenaltyRuns = cleanState.wicketPenaltyRuns,
                opener1 = cleanState.opener1,
                opener2 = cleanState.opener2,
                openingBowler = cleanState.openingBowler,
                venue = cleanState.venue,
                ballType = cleanState.ballType,
                matchType = cleanState.matchType,
                groundSize = cleanState.groundSize,
                masterOversPerInnings = cleanState.masterOversCount,
                masterOverRunMultiplier = 2,
                masterOverWicketPenalty = -cleanState.masterOverWicketDeduction,
                masterOverDoubleExtras = cleanState.masterOverDoubleExtras,
                allowRetire = cleanState.allowRetire,
                matchTitle = cleanState.matchTitle
            )
            if (schedule) repository.markScheduled(matchId)
            onMatchCreated(matchId)
        }
    }

    /** Unequal teams: once a side has 2+ real names, its unfilled "Striker 4"-style slots are dropped. */
    private fun dropPlaceholders(list: List<String>, prefix: String, keep: Set<String>): List<String> {
        val dummy = Regex("^$prefix \\d+$")
        val real = list.filter { it.isNotBlank() && !dummy.matches(it.trim()) }
        return if (real.size >= 2) list.filter { it in real || (it.isNotBlank() && it in keep) } else list
    }

    private fun resizeRoster(current: List<String>, targetSize: Int, prefix: String): List<String> {
        return if (current.size >= targetSize) {
            current.take(targetSize)
        } else {
            current + List(targetSize - current.size) { "$prefix ${current.size + it + 1}" }
        }
    }

    private fun syncOpeners(state: MatchSetupState): MatchSetupState {
        val batRoster = state.battingFirstRoster
        val bowlRoster = state.bowlingFirstRoster
        val op1 = if (state.opener1 in batRoster) state.opener1 else ""
        val op2 = if (state.opener2 in batRoster && state.opener2 != op1) state.opener2 else ""
        val bowler = if (state.openingBowler in bowlRoster) state.openingBowler else ""
        return state.copy(opener1 = op1, opener2 = op2, openingBowler = bowler)
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SetupViewModel(repository) as T
    }
}
