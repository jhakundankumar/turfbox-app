package com.example.data.transfer

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.CRC32
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class TransferredMatchBundle(
    val match: MatchEntity,
    val balls: List<BallEntity>,
    val profiles: List<PlayerProfileEntity>
)

data class TransferQrPayload(
    val sessionId: String,
    val title: String,
    val scoreSummary: String
)

object MatchTransferCodec {

    private const val SESSION_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun generateSessionId(length: Int = 6): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(SESSION_ALPHABET[secureRandom.nextInt(SESSION_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun encodeQrPayload(payload: TransferQrPayload): String {
        return JSONObject().apply {
            put("app", "turfbox")
            put("v", 1)
            put("sid", payload.sessionId)
            put("t", payload.title.take(40))
            put("s", payload.scoreSummary.take(40))
        }.toString()
    }

    fun parseQrPayload(raw: String): TransferQrPayload? {
        val trimmed = raw.trim()
        // Allow direct 6-character manual session codes too
        if (trimmed.length == 6 && trimmed.all { it.isLetterOrDigit() }) {
            return TransferQrPayload(
                sessionId = trimmed.uppercase(),
                title = "Live Match",
                scoreSummary = ""
            )
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            if (obj.optString("app") != "turfbox") return null
            val sid = obj.optString("sid", "").trim().uppercase()
            if (sid.length != 6) return null
            TransferQrPayload(
                sessionId = sid,
                title = obj.optString("t", "Live Match"),
                scoreSummary = obj.optString("s", "")
            )
        }.getOrNull()
    }

    fun compressBundle(bundle: TransferredMatchBundle): ByteArray {
        val jsonStr = encodeBundleJson(bundle)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(jsonStr.toByteArray(Charsets.UTF_8))
        }
        return bos.toByteArray()
    }

    fun decompressBundle(compressed: ByteArray): TransferredMatchBundle {
        val rawJson = GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
            gzip.readBytes().toString(Charsets.UTF_8)
        }
        return decodeBundleJson(rawJson)
    }

    fun computeCrc32(bytes: ByteArray): Long {
        val crc = CRC32()
        crc.update(bytes)
        return crc.value
    }

    fun encodeBundleJson(bundle: TransferredMatchBundle): String {
        val m = bundle.match
        val root = JSONObject()
        root.put("v", 1)
        root.put("match", JSONObject().apply {
            put("teamAName", m.teamAName)
            put("teamBName", m.teamBName)
            put("teamAPlayersSerialized", m.teamAPlayersSerialized)
            put("teamBPlayersSerialized", m.teamBPlayersSerialized)
            put("totalOvers", m.totalOvers)
            put("playersPerTeam", m.playersPerTeam)
            put("tossWinner", m.tossWinner)
            put("tossDecision", m.tossDecision)
            put("lastManStanding", m.lastManStanding)
            put("wideRunValue", m.wideRunValue)
            put("noBallRunValue", m.noBallRunValue)
            put("reballOnWide", m.reballOnWide)
            put("reballOnNoBall", m.reballOnNoBall)
            put("wicketPenaltyRuns", m.wicketPenaltyRuns)
            put("status", m.status)
            put("currentInnings", m.currentInnings)
            put("inn1Opener1", m.inn1Opener1)
            put("inn1Opener2", m.inn1Opener2)
            put("inn1OpeningBowler", m.inn1OpeningBowler)
            put("inn2Opener1", m.inn2Opener1)
            put("inn2Opener2", m.inn2Opener2)
            put("inn2OpeningBowler", m.inn2OpeningBowler)
            put("activeStriker", m.activeStriker)
            put("activeNonStriker", m.activeNonStriker)
            put("activeBowler", m.activeBowler)
            put("inn1Declared", m.inn1Declared)
            put("inn2Declared", m.inn2Declared)
            put("venue", m.venue)
            put("ballType", m.ballType)
            put("matchType", m.matchType)
            put("groundSize", m.groundSize)
            put("enableMasterOver", m.enableMasterOver)
            put("masterOversPerInnings", m.masterOversPerInnings)
            put("masterOverRunMultiplier", m.masterOverRunMultiplier)
            put("masterOverWicketPenalty", m.masterOverWicketPenalty)
            put("masterOverDoubleExtras", m.masterOverDoubleExtras)
            put("allowRetire", m.allowRetire)
            put("matchTitle", m.matchTitle)
            put("masterOverActiveInCurrentOver", m.masterOverActiveInCurrentOver)
            put("resultSummary", m.resultSummary)
            put("createdAt", m.createdAt)
            put("updatedAt", m.updatedAt)
        })

        val ballsArr = JSONArray()
        bundle.balls.sortedBy { it.sequenceNumber }.forEach { b ->
            ballsArr.put(
                JSONObject().apply {
                    put("in", b.inningsNumber)
                    put("sq", b.sequenceNumber)
                    put("ov", b.overNumber)
                    put("bi", b.ballInOver)
                    put("st", b.strikerName)
                    put("ns", b.nonStrikerName)
                    put("bw", b.bowlerName)
                    put("rs", b.runsScored)
                    put("er", b.extraRuns)
                    put("et", b.extraType)
                    put("lg", b.isLegalDelivery)
                    put("ma", b.isManualOverAdvance)
                    put("mo", b.isMasterOver)
                    put("wk", b.isWicket)
                    put("wt", b.wicketType)
                    put("db", b.dismissedBatterName)
                    put("fn", b.fielderName)
                    put("as", b.afterStrikerName)
                    put("an", b.afterNonStrikerName)
                    put("ab", b.afterBowlerName)
                    put("ts", b.timestamp)
                    if (b.shotZone >= 0) put("sz", b.shotZone)
                }
            )
        }
        root.put("balls", ballsArr)

        val profilesArr = JSONArray()
        bundle.profiles.forEach { p ->
            profilesArr.put(
                JSONObject().apply {
                    put("n", p.name)
                    put("bo", p.preferredBattingOrder)
                    put("bp", p.battingPosition)
                    put("bs", p.bowlingStyle)
                }
            )
        }
        root.put("profiles", profilesArr)

        return root.toString()
    }

    fun decodeBundleJson(raw: String): TransferredMatchBundle {
        val root = JSONObject(raw)
        val o = root.getJSONObject("match")
        val match = MatchEntity(
            id = 0L,
            teamAName = o.getString("teamAName"),
            teamBName = o.getString("teamBName"),
            teamAPlayersSerialized = o.optString("teamAPlayersSerialized", ""),
            teamBPlayersSerialized = o.optString("teamBPlayersSerialized", ""),
            totalOvers = o.optInt("totalOvers", 6),
            playersPerTeam = o.optInt("playersPerTeam", 7),
            tossWinner = o.optString("tossWinner", "A"),
            tossDecision = o.optString("tossDecision", "BAT"),
            lastManStanding = o.optBoolean("lastManStanding", true),
            wideRunValue = o.optInt("wideRunValue", 1),
            noBallRunValue = o.optInt("noBallRunValue", 1),
            reballOnWide = o.optBoolean("reballOnWide", true),
            reballOnNoBall = o.optBoolean("reballOnNoBall", true),
            wicketPenaltyRuns = o.optInt("wicketPenaltyRuns", 0),
            status = o.optString("status", "IN_PROGRESS"),
            currentInnings = o.optInt("currentInnings", 1),
            inn1Opener1 = o.optString("inn1Opener1", ""),
            inn1Opener2 = o.optString("inn1Opener2", ""),
            inn1OpeningBowler = o.optString("inn1OpeningBowler", ""),
            inn2Opener1 = o.optString("inn2Opener1", ""),
            inn2Opener2 = o.optString("inn2Opener2", ""),
            inn2OpeningBowler = o.optString("inn2OpeningBowler", ""),
            activeStriker = o.optString("activeStriker", ""),
            activeNonStriker = o.optString("activeNonStriker", ""),
            activeBowler = o.optString("activeBowler", ""),
            inn1Declared = o.optBoolean("inn1Declared", false),
            inn2Declared = o.optBoolean("inn2Declared", false),
            venue = o.optString("venue", "Box Cricket Turf"),
            ballType = o.optString("ballType", "Tennis Ball"),
            matchType = o.optString("matchType", "Box Cricket"),
            groundSize = o.optString("groundSize", "Small (Indoor)"),
            enableMasterOver = o.optBoolean("enableMasterOver", false),
            masterOversPerInnings = o.optInt("masterOversPerInnings", 0),
            masterOverRunMultiplier = o.optInt("masterOverRunMultiplier", 2).coerceIn(1, 5),
            masterOverWicketPenalty = o.optInt("masterOverWicketPenalty", -10),
            masterOverDoubleExtras = o.optBoolean("masterOverDoubleExtras", true),
            allowRetire = o.optBoolean("allowRetire", true),
            matchTitle = o.optString("matchTitle", ""),
            tournamentId = null,
            masterOverActiveInCurrentOver = o.optBoolean("masterOverActiveInCurrentOver", false),
            resultSummary = o.optString("resultSummary", ""),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = System.currentTimeMillis()
        )

        val balls = mutableListOf<BallEntity>()
        root.optJSONArray("balls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                balls.add(
                    BallEntity(
                        id = 0L,
                        matchId = 0L,
                        inningsNumber = b.optInt("in", 1),
                        sequenceNumber = b.optInt("sq", i + 1),
                        overNumber = b.optInt("ov", 0),
                        ballInOver = b.optInt("bi", 1),
                        strikerName = b.optString("st", ""),
                        nonStrikerName = b.optString("ns", ""),
                        bowlerName = b.optString("bw", ""),
                        runsScored = b.optInt("rs", 0),
                        extraRuns = b.optInt("er", 0),
                        extraType = b.optString("et", "NONE"),
                        isLegalDelivery = b.optBoolean("lg", true),
                        isManualOverAdvance = b.optBoolean("ma", false),
                        isMasterOver = b.optBoolean("mo", false),
                        isWicket = b.optBoolean("wk", false),
                        wicketType = b.optString("wt", "NONE"),
                        dismissedBatterName = b.optString("db", ""),
                        fielderName = b.optString("fn", ""),
                        afterStrikerName = b.optString("as", ""),
                        afterNonStrikerName = b.optString("an", ""),
                        afterBowlerName = b.optString("ab", ""),
                        timestamp = b.optLong("ts", System.currentTimeMillis()),
                        shotZone = b.optInt("sz", -1)
                    )
                )
            }
        }

        val profiles = mutableListOf<PlayerProfileEntity>()
        root.optJSONArray("profiles")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val name = p.optString("n", "").trim()
                if (name.isNotBlank()) {
                    profiles.add(
                        PlayerProfileEntity(
                            id = 0L,
                            name = name,
                            preferredBattingOrder = p.optString("bo", "Top Order (1-3)"),
                            battingPosition = p.optInt("bp", 1),
                            bowlingStyle = p.optString("bs", "Fast")
                        )
                    )
                }
            }
        }

        return TransferredMatchBundle(match = match, balls = balls, profiles = profiles)
    }

    fun generateQrBitmap(content: String, sizePx: Int = 560): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    fun decodeQrFromImageProxy(image: ImageProxy): String? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val yData = if (pixelStride == 1 && rowStride == width) {
            ByteArray(buffer.remaining()).also { buffer.get(it) }
        } else {
            // Compact Y-plane row by row to handle padded camera buffers reliably
            val out = ByteArray(width * height)
            val rowBuffer = ByteArray(rowStride)
            for (row in 0 until height) {
                val toRead = minOf(rowStride, buffer.remaining())
                if (toRead <= 0) break
                buffer.get(rowBuffer, 0, toRead)
                if (pixelStride == 1) {
                    System.arraycopy(rowBuffer, 0, out, row * width, minOf(width, toRead))
                } else {
                    for (col in 0 until width) {
                        val srcIdx = col * pixelStride
                        if (srcIdx < toRead) {
                            out[row * width + col] = rowBuffer[srcIdx]
                        }
                    }
                }
            }
            out
        }

        val source = PlanarYUVLuminanceSource(
            yData,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true
        )
        return runCatching {
            QRCodeReader().decode(bitmap, hints).text
        }.getOrNull()
    }
}
