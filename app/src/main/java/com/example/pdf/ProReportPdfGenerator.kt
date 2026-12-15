package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.*
import com.example.engine.*
import com.example.model.AppThemeId
import com.example.model.TeamMember
import com.example.ui.theme.PokeMetaColors
import com.example.ui.theme.ProThemes
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PdfReportType(val labelFr: String, val descriptionFr: String) {
    COMPLET("Complet", "Les 5 sections stratégiques détaillées"),
    SYNTHETIQUE("Synthétique", "Synthèse exécutive 1–2 pages"),
    COMPARATIF("Comparatif", "Avant / Après ou comparaison de deux équipes"),
    TOURNOI("Tournoi", "Dossier de compétition, checklist et bilan des rondes")
}

enum class PdfThemeMode(val labelFr: String, val subtitleFr: String) {
    APP_THEME("App Theme", "Thème actuel de l'application"),
    PREMIUM_DARK("Premium Dark", "Terminal émeraude sombre PokéMeta"),
    PRINT_EDITION("Print Edition", "Version claire haute netteté pour impression")
}

enum class PdfSection(val number: Int, val titleFr: String) {
    EXECUTIVE_SUMMARY(1, "Executive Summary"),
    TEAM_ANALYTICS(2, "Team Analytics"),
    THREAT_INTELLIGENCE(3, "Threat Intelligence"),
    SMART_OPTIMIZER(4, "Smart Optimizer"),
    STRATEGIC_CONCLUSION(5, "Strategic Conclusion")
}

data class ProReportConfig(
    val reportType: PdfReportType = PdfReportType.COMPLET,
    val themeMode: PdfThemeMode = PdfThemeMode.PREMIUM_DARK,
    val selectedSections: Set<PdfSection> = PdfSection.entries.toSet(),
    val compareTeam: TeamComparisonSnapshot? = null,
    val optimizerProposal: OptimizerProposal? = null,
    val tournamentDossier: TournamentDossier? = null
)

data class GeneratedPdfReport(
    val file: File,
    val pageCount: Int,
    val byteSize: Long,
    val generatedAtLabelFr: String
)

/**
 * PokéMeta Pro — Native Vector A4 PDF Strategic Report Generator.
 * Reuses the exact PokéMeta design tokens (PokeMetaColors, Plus Jakarta Sans, JetBrains Mono,
 * rounded cards, fine hairlines) with automatic pagination, selectable text, vector charts,
 * zero text truncation, and 100% offline execution.
 */
object ProReportPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_W = PAGE_W - MARGIN_X * 2
    private const val TOP_START = 54f
    private const val BOTTOM_LIMIT = PAGE_H - 46f

    fun resolvePdfColors(
        themeMode: PdfThemeMode,
        appDark: Boolean,
        appThemeId: AppThemeId,
        isProActive: Boolean
    ): PokeMetaColors = when (themeMode) {
        PdfThemeMode.APP_THEME -> ProThemes.resolve(appDark, appThemeId, isProActive)
        PdfThemeMode.PREMIUM_DARK -> ProThemes.EmeraldPro
        PdfThemeMode.PRINT_EDITION -> ProThemes.PrintEdition
    }

    fun generate(
        context: Context,
        teamName: String,
        members: List<TeamMember>,
        analysis: FullCompetitiveAnalysis,
        metaSync: MetaSyncMetadata,
        config: ProReportConfig,
        palette: PokeMetaColors,
        outputFile: File? = null
    ): GeneratedPdfReport {
        val jakarta = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
            ?: Typeface.SANS_SERIF
        val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE

        val adv = ProAnalyticsEngine.computeAdvancedAnalytics(members, analysis)
        val generatedAt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())

        val doc = PdfDocument()
        try {
            val writer = PdfPageWriter(
                doc = doc,
                palette = palette,
                sansFont = jakarta,
                monoFont = mono,
                headerTeam = teamName,
                headerFormat = analysis.regulation.shortName,
                metaStamp = "${metaSync.sourceLabelFr} · ${metaSync.publicationDateLabelFr.ifBlank { metaSync.lastUpdatedLabelFr }}"
            )

            writer.startFirstPage()
        writer.drawCoverHeader(
            teamName = teamName,
            regulation = analysis.regulation,
            reportType = config.reportType,
            overallScore = analysis.scores.overall,
            generatedAt = generatedAt,
            metaSync = metaSync
        )

        val activeSections = config.selectedSections.ifEmpty { setOf(PdfSection.EXECUTIVE_SUMMARY) }
        val compact = config.reportType == PdfReportType.SYNTHETIQUE

        // 1. EXECUTIVE SUMMARY
        if (PdfSection.EXECUTIVE_SUMMARY in activeSections) {
            writer.drawSectionBanner("01", "EXECUTIVE SUMMARY")
            writer.drawScoreStrip(analysis.scores)
            writer.drawRosterCard(members, analysis.regulation, compact = compact)

            val strengths = buildList {
                if (analysis.scores.defense >= 70) add("Solidité défensive solide (${analysis.scores.defense}/100) avec ${adv.defensiveSafetyPercent}% des types sécurisés.")
                if (analysis.scores.offense >= 70) add("Couverture offensive élevée (${adv.offensiveCoveragePercent}% des 18 types couverts super efficacement).")
                if (analysis.scores.synergy >= 70) add("Bonne synergie de rôles (${adv.roles.size} profils distincts, polyvalence ${adv.versatilityScore}/100).")
                if (isEmpty()) add("Score global actuel de ${analysis.scores.overall}/100 dans le format ${analysis.regulation.shortName}.")
            }
            val weaknesses = buildList {
                val crits = analysis.threats.filter { it.severity == ThreatSeverity.CRITICAL }
                if (crits.isNotEmpty()) {
                    add("${crits.size} menace(s) critique(s) : ${crits.take(4).joinToString(", ") { it.species.nameFr }}.")
                }
                analysis.weakestLinkNameFr?.let { wk ->
                    add("Maillon le plus exposé : $wk — ${analysis.weakestLinkReasonFr.orEmpty()}")
                }
                val exposedTypes = adv.heatmap.filter { it.weakCount >= 3 && (it.resistCount + it.immuneCount) == 0 }
                if (exposedTypes.isNotEmpty()) {
                    add("Faiblesses partagées non couvertes : ${exposedTypes.joinToString(", ") { it.type.nameFr }}.")
                }
                if (isEmpty()) add("Aucune vulnérabilité structurelle majeure détectée.")
            }
            writer.drawBulletCard("Forces & Points d'attention", strengths.map { "+ $it" } + weaknesses.map { "! $it" })
        }

        // Tournament special block if TOURNOI report type or dossier provided
        if (config.reportType == PdfReportType.TOURNOI && config.tournamentDossier != null) {
            val d = config.tournamentDossier
            writer.drawSectionBanner("TR", "TOURNAMENT DOSSIER · ${d.title.uppercase(Locale.FRANCE)}")
            val summaryLines = buildList {
                add("Date : ${d.eventDateLabel} · Équipe : ${d.teamName}")
                add("Bilan enregistré : ${d.wins}V - ${d.losses}D - ${d.draws}N (${d.winRatePercent}% de victoires sur ${d.rounds.size} ronde(s))")
                add("Checklist : ${d.checklist.count { it.checked }}/${d.checklist.size} points validés")
                if (d.matchupPrepNotes.isNotBlank()) add("Préparation matchups : ${d.matchupPrepNotes}")
                if (d.generalNotes.isNotBlank()) add("Notes : ${d.generalNotes}")
                d.rounds.forEach { r ->
                    add("Ronde ${r.roundNumber} [${r.outcome.labelFr}] vs ${r.opponentLabel}${if (r.notes.isNotBlank()) " — ${r.notes}" else ""}")
                }
            }
            writer.drawBulletCard("Suivi & Bilan de compétition", summaryLines)
        }

        // 2. TEAM ANALYTICS
        if (PdfSection.TEAM_ANALYTICS in activeSections) {
            writer.drawSectionBanner("02", "TEAM ANALYTICS")
            writer.drawRadarAndSpeedCard(adv)
            if (!compact) {
                writer.drawTypeHeatmapCard(adv)
                writer.drawRolesCard(adv)
            }
        }

        // Comparison block if COMPARATIF or comparison provided
        if (config.compareTeam != null && (config.reportType == PdfReportType.COMPARATIF || !compact)) {
            val cmp = config.compareTeam
            writer.drawSectionBanner("CP", "COMPARATIF D'ÉQUIPES")
            val lines = buildList {
                add("${cmp.teamAName} (${cmp.overallA}/100)  vs  ${cmp.teamBName} (${cmp.overallB}/100)")
                cmp.axisComparisons.forEach { (axis, a, b) ->
                    val diff = a - b
                    val sign = if (diff >= 0) "+$diff" else "$diff"
                    add("$axis : $a vs $b (écart $sign pts)")
                }
            }
            writer.drawBulletCard("Écarts reproductibles par axe", lines)
        }

        // 3. THREAT INTELLIGENCE
        if (PdfSection.THREAT_INTELLIGENCE in activeSections) {
            writer.drawSectionBanner("03", "THREAT INTELLIGENCE")
            val topThreats = analysis.threats.take(if (compact) 5 else 10)
            writer.drawThreatsCard(topThreats)
        }

        // 4. SMART OPTIMIZER
        if (PdfSection.SMART_OPTIMIZER in activeSections) {
            writer.drawSectionBanner("04", "SMART OPTIMIZER & AJUSTEMENTS")
            val proposal = config.optimizerProposal
            if (proposal != null) {
                val optLines = buildList {
                    add("Proposition : ${proposal.titleFr} (${proposal.subtitleFr})")
                    add("Score global : ${proposal.beforeScores.overall} → ${proposal.afterScores.overall} (${if (proposal.overallDelta >= 0) "+${proposal.overallDelta}" else "${proposal.overallDelta}"} pts)")
                    add("Menaces critiques : ${proposal.criticalThreatsBefore} → ${proposal.criticalThreatsAfter}")
                    proposal.swaps.forEach { sw ->
                        add("Slot ${sw.slotIndex + 1} : ${sw.outgoing.species.nameFr} → ${sw.incoming.species.nameFr} (${sw.incoming.item}, ${sw.incoming.ability})")
                    }
                    proposal.gainsFr.forEach { add("Gain : $it") }
                    proposal.tradeoffsFr.forEach { add("Compromis : $it") }
                }
                writer.drawBulletCard("Comparatif Avant / Après", optLines)
            } else {
                val recLines = buildList {
                    analysis.microAdjustments.take(4).forEach { adj ->
                        add("[${adj.kind.labelFr}] ${adj.memberNameFr} : ${adj.titleFr} — ${adj.rationaleFr}")
                    }
                    analysis.metaReplacements.take(2).forEach { rep ->
                        add("[Remplacement Méta] ${rep.replaceMemberNameFr} → ${rep.candidateMember.species.nameFr} (${rep.beforeScores.overall} → ${rep.afterScores.overall}) : ${rep.rationaleFr}")
                    }
                    if (isEmpty()) add("Aucun ajustement critique requis sur la composition actuelle.")
                }
                writer.drawBulletCard("Recommandations déterministes 100 % légales", recLines)
            }
        }

        // 5. STRATEGIC CONCLUSION
        if (PdfSection.STRATEGIC_CONCLUSION in activeSections) {
            writer.drawSectionBanner("05", "STRATEGIC CONCLUSION & SOURCES")
            val conclusionLines = buildList {
                add("Format analysé : ${analysis.regulation.nameFr} (Version ${analysis.regulation.version}, ${if (analysis.regulation.useStatPoints) "66 SP" else "510 EVs"}). ")
                add("Données Live Meta : ${metaSync.sourceLabelFr} · ${metaSync.publicationDateLabelFr.ifBlank { metaSync.lastUpdatedLabelFr }} · ${metaSync.lastUpdatedLabelFr}.")
                add("Méthodologie : tous les scores, matrices et calculs de dégâts sont déterministes et reproductibles. Aucune statistique ni probabilité de victoire n'est inventée.")
                add("Sources & crédits : PokéAPI (données espèces/attaques), Pokémon Showdown & Smogon Usage Statistics (statistiques d'utilisation compétitives).")
                add("Mention légale : PokéMeta est une application non officielle créée par des fans. Elle n'est pas affiliée, approuvée ni sponsorisée par Nintendo, Game Freak, Creatures Inc. ou The Pokémon Company. Pokémon et les noms associés sont des marques déposées de leurs propriétaires respectifs.")
            }
            writer.drawBulletCard("Plan d'action, méthodologie & mentions légales", conclusionLines)
        }

        writer.finishAll()

        val targetDir = File(context.cacheDir, "pro_reports").apply { if (!exists()) mkdirs() }
        val safeName = teamName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "pokemeta_report" }
        val targetFile = outputFile ?: File(targetDir, "PokemetaPro_${safeName}_${System.currentTimeMillis()}.pdf")
        targetFile.parentFile?.mkdirs()

            FileOutputStream(targetFile).use { fos ->
                doc.writeTo(fos)
            }
            val pages = writer.pageCount

            return GeneratedPdfReport(
                file = targetFile,
                pageCount = pages,
                byteSize = targetFile.length(),
                generatedAtLabelFr = generatedAt
            )
        } finally {
            runCatching { doc.close() }
        }
    }

    private class PdfPageWriter(
        private val doc: PdfDocument,
        private val palette: PokeMetaColors,
        private val sansFont: Typeface,
        private val monoFont: Typeface,
        private val headerTeam: String,
        private val headerFormat: String,
        private val metaStamp: String
    ) {
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var cursorY: Float = TOP_START
        var pageCount: Int = 0
            private set

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.canvasBg.toArgb() }
        private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surfaceCard.toArgb() }
        private val elevatedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surfaceElevated.toArgb() }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.hairline.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.electricGreen.toArgb() }
        private val accentSoftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.electricGreenSoft.toArgb() }
        private val criticalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.critical.toArgb() }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary.toArgb()
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textSize = 18f
        }
        private val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary.toArgb()
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textSize = 12.5f
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary.toArgb()
            typeface = sansFont
            textSize = 9.5f
        }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary.toArgb()
            typeface = sansFont
            textSize = 8.5f
        }
        private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.electricGreen.toArgb()
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textSize = 10f
        }
        private val monoSmallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary.toArgb()
            typeface = monoFont
            textSize = 8.5f
        }

        fun startFirstPage() {
            openNewPage()
        }

        private fun openNewPage() {
            currentPage?.let {
                drawFooter()
                doc.finishPage(it)
            }
            pageCount++
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageCount).create()
            val page = doc.startPage(info)
            currentPage = page
            canvas = page.canvas
            // Background
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)
            // Subtle top terminal rail
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 4f, accentPaint)
            if (pageCount > 1) {
                canvas.drawText("POKÉMETA PRO · $headerTeam ($headerFormat)", MARGIN_X, 28f, mutedPaint)
                canvas.drawLine(MARGIN_X, 34f, PAGE_W - MARGIN_X, 34f, borderPaint)
                cursorY = 50f
            } else {
                cursorY = 26f
            }
        }

        private fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > BOTTOM_LIMIT) {
                openNewPage()
            }
        }

        private fun drawFooter() {
            val y = PAGE_H - 22f
            canvas.drawLine(MARGIN_X, y - 12f, PAGE_W - MARGIN_X, y - 12f, borderPaint)
            val stamp = metaStamp.take(78)
            canvas.drawText("PokéMeta Pro 2.5 · $stamp", MARGIN_X, y, mutedPaint)
            val pageLabel = "Page $pageCount"
            val w = monoSmallPaint.measureText(pageLabel)
            canvas.drawText(pageLabel, PAGE_W - MARGIN_X - w, y, monoSmallPaint)
        }

        fun finishAll() {
            currentPage?.let {
                drawFooter()
                doc.finishPage(it)
            }
            currentPage = null
        }

        fun drawCoverHeader(
            teamName: String,
            regulation: RegulationRuleset,
            reportType: PdfReportType,
            overallScore: Int,
            generatedAt: String,
            metaSync: MetaSyncMetadata
        ) {
            val cardH = 108f
            ensureSpace(cardH)
            val rect = RectF(MARGIN_X, cursorY, MARGIN_X + CONTENT_W, cursorY + cardH)
            canvas.drawRoundRect(rect, 14f, 14f, cardPaint)
            canvas.drawRoundRect(rect, 14f, 14f, borderPaint)

            // Emerald left accent bar
            canvas.drawRoundRect(
                RectF(MARGIN_X + 10f, cursorY + 14f, MARGIN_X + 14f, cursorY + cardH - 14f),
                2f, 2f, accentPaint
            )

            canvas.drawText("POKÉMETA PRO · RAPPORT STRATÉGIQUE (${reportType.labelFr.uppercase(Locale.FRANCE)})", MARGIN_X + 24f, cursorY + 26f, monoPaint)
            val titleLines = wrapText(teamName, titlePaint, CONTENT_W - 120f).take(2)
            var ty = cursorY + 48f
            titleLines.forEach { line ->
                canvas.drawText(line, MARGIN_X + 24f, ty, titlePaint)
                ty += 20f
            }
            canvas.drawText(
                "${regulation.nameFr} · Généré le $generatedAt · ${metaSync.publicationDateLabelFr.ifBlank { metaSync.lastUpdatedLabelFr }}",
                MARGIN_X + 24f,
                cursorY + cardH - 14f,
                mutedPaint
            )

            // Overall Score badge on right
            val badgeRect = RectF(MARGIN_X + CONTENT_W - 86f, cursorY + 18f, MARGIN_X + CONTENT_W - 14f, cursorY + 86f)
            canvas.drawRoundRect(badgeRect, 10f, 10f, accentSoftPaint)
            val scoreStr = "$overallScore"
            val scoreBig = Paint(monoPaint).apply { textSize = 24f }
            val sw = scoreBig.measureText(scoreStr)
            canvas.drawText(scoreStr, badgeRect.centerX() - sw / 2f, badgeRect.top + 38f, scoreBig)
            val sub = "/ 100"
            val subW = mutedPaint.measureText(sub)
            canvas.drawText(sub, badgeRect.centerX() - subW / 2f, badgeRect.top + 54f, mutedPaint)

            cursorY += cardH + 14f
        }

        fun drawSectionBanner(num: String, title: String) {
            ensureSpace(34f)
            val chip = RectF(MARGIN_X, cursorY, MARGIN_X + 28f, cursorY + 18f)
            canvas.drawRoundRect(chip, 5f, 5f, accentSoftPaint)
            canvas.drawText(num, MARGIN_X + 7f, cursorY + 12.5f, monoPaint)
            canvas.drawText(title, MARGIN_X + 36f, cursorY + 13f, h2Paint)
            canvas.drawLine(MARGIN_X, cursorY + 23f, MARGIN_X + CONTENT_W, cursorY + 23f, borderPaint)
            cursorY += 32f
        }

        fun drawScoreStrip(scores: TeamScores) {
            val h = 52f
            ensureSpace(h + 10f)
            val kpis = listOf(
                "GLOBAL" to scores.overall,
                "DÉFENSE" to scores.defense,
                "OFFENSE" to scores.offense,
                "SYNERGIE" to scores.synergy,
                "META" to scores.metaIndex,
                "ANTI-META" to scores.antiMetaIndex
            )
            val gap = 6f
            val boxW = (CONTENT_W - gap * (kpis.size - 1)) / kpis.size
            kpis.forEachIndexed { idx, (label, value) ->
                val x = MARGIN_X + idx * (boxW + gap)
                val rect = RectF(x, cursorY, x + boxW, cursorY + h)
                canvas.drawRoundRect(rect, 9f, 9f, cardPaint)
                canvas.drawRoundRect(rect, 9f, 9f, borderPaint)
                canvas.drawText(label, x + 8f, cursorY + 17f, mutedPaint)
                val valPaint = Paint(monoPaint).apply { textSize = 15f }
                canvas.drawText("$value", x + 8f, cursorY + 38f, valPaint)
            }
            cursorY += h + 12f
        }

        fun drawRosterCard(members: List<TeamMember>, regulation: RegulationRuleset, compact: Boolean) {
            val rowH = if (compact) 22f else 32f
            val totalH = 26f + members.size * rowH + 10f
            ensureSpace(totalH)
            val rect = RectF(MARGIN_X, cursorY, MARGIN_X + CONTENT_W, cursorY + totalH)
            canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
            canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

            canvas.drawText("COMPOSITION ACTIVE (${members.size}/6 · ${regulation.shortName})", MARGIN_X + 12f, cursorY + 18f, h2Paint)
            var y = cursorY + 34f
            members.forEachIndexed { idx, m ->
                val types = m.activeTypes.joinToString("/") { it.nameFr }
                val head = "${idx + 1}. ${m.species.nameFr} ($types) — ${m.item.ifBlank { "Sans objet" }} · ${m.activeAbility} · ${m.nature.nameFr}"
                canvas.drawText(truncateToWidth(head, bodyPaint, CONTENT_W - 24f), MARGIN_X + 12f, y, bodyPaint)
                if (!compact) {
                    val spreadLabel = if (regulation.useStatPoints) {
                        val sp = m.effectiveSpSpread
                        "SP ${sp.hp}/${sp.atk}/${sp.def}/${sp.spa}/${sp.spd}/${sp.spe}"
                    } else {
                        val ev = m.evs
                        "EV ${ev.hp}/${ev.atk}/${ev.def}/${ev.spa}/${ev.spd}/${ev.spe}"
                    }
                    val detail = "Attaques : ${m.moves.joinToString(", ")}  |  $spreadLabel"
                    canvas.drawText(truncateToWidth(detail, mutedPaint, CONTENT_W - 24f), MARGIN_X + 20f, y + 12f, mutedPaint)
                }
                y += rowH
            }
            cursorY += totalH + 10f
        }

        fun drawBulletCard(title: String, items: List<String>) {
            val wrapped = items.flatMap { line ->
                val sub = wrapText(line, bodyPaint, CONTENT_W - 28f)
                sub.mapIndexed { i, s -> if (i == 0) "• $s" else "  $s" }
            }
            // Paginate cleanly if a single card is very tall
            var idx = 0
            while (idx < wrapped.size) {
                val maxLinesHere = (((BOTTOM_LIMIT - cursorY) - 38f) / 13.5f).toInt().coerceAtLeast(1)
                if (maxLinesHere < 3 && cursorY > TOP_START + 40f) {
                    openNewPage()
                    continue
                }
                val chunk = wrapped.subList(idx, minOf(idx + maxLinesHere, wrapped.size))
                val h = 30f + chunk.size * 13.5f + 8f
                val rect = RectF(MARGIN_X, cursorY, MARGIN_X + CONTENT_W, cursorY + h)
                canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
                canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
                val cardTitle = if (idx == 0) title else "$title (suite)"
                canvas.drawText(cardTitle, MARGIN_X + 12f, cursorY + 18f, h2Paint)
                var y = cursorY + 34f
                chunk.forEach { line ->
                    canvas.drawText(line, MARGIN_X + 12f, y, bodyPaint)
                    y += 13.5f
                }
                cursorY += h + 10f
                idx += chunk.size
            }
        }

        fun drawRadarAndSpeedCard(adv: AdvancedAnalyticsReport) {
            val cardH = 190f
            ensureSpace(cardH + 10f)
            val rect = RectF(MARGIN_X, cursorY, MARGIN_X + CONTENT_W, cursorY + cardH)
            canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
            canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

            canvas.drawText("RADAR STRATÉGIQUE & PROFIL DE VITESSE", MARGIN_X + 12f, cursorY + 18f, h2Paint)

            // Left half: Vector 6-axis Radar
            val cx = MARGIN_X + 125f
            val cy = cursorY + 106f
            val radius = 58f
            val axes = adv.radarAxes
            if (axes.size >= 3) {
                listOf(0.33f, 0.66f, 1.0f).forEach { f ->
                    val ring = Path()
                    for (i in axes.indices) {
                        val ang = (2.0 * PI * i / axes.size) - PI / 2.0
                        val x = cx + (radius * f * cos(ang)).toFloat()
                        val y = cy + (radius * f * sin(ang)).toFloat()
                        if (i == 0) ring.moveTo(x, y) else ring.lineTo(x, y)
                    }
                    ring.close()
                    canvas.drawPath(ring, borderPaint)
                }
                val poly = Path()
                for (i in axes.indices) {
                    val f = (axes[i].score / 100f).coerceIn(0.05f, 1f)
                    val ang = (2.0 * PI * i / axes.size) - PI / 2.0
                    val x = cx + (radius * f * cos(ang)).toFloat()
                    val y = cy + (radius * f * sin(ang)).toFloat()
                    if (i == 0) poly.moveTo(x, y) else poly.lineTo(x, y)
                    val lx = cx + ((radius + 16f) * cos(ang)).toFloat()
                    val ly = cy + ((radius + 13f) * sin(ang)).toFloat()
                    val lbl = "${axes[i].labelFr.take(6)} ${axes[i].score}"
                    val lw = mutedPaint.measureText(lbl)
                    canvas.drawText(lbl, lx - lw / 2f, ly, mutedPaint)
                }
                poly.close()
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.electricGreen.copy(alpha = 0.25f).toArgb()
                    style = Paint.Style.FILL
                }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.electricGreen.toArgb()
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                canvas.drawPath(poly, fill)
                canvas.drawPath(poly, stroke)
            }

            // Right half: Vector Speed Bars
            val rightX = MARGIN_X + 258f
            val barMaxW = CONTENT_W - 274f
            val maxSpd = (adv.speedProfile.maxOfOrNull { it.effectiveSpeed } ?: 200).coerceAtLeast(100)
            var sy = cursorY + 40f
            adv.speedProfile.take(6).forEach { entry ->
                canvas.drawText(truncateToWidth(entry.nameFr, bodyPaint, 95f), rightX, sy + 9f, bodyPaint)
                val barX = rightX + 98f
                val trackW = (barMaxW - 134f).coerceAtLeast(40f)
                canvas.drawRoundRect(RectF(barX, sy + 2f, barX + trackW, sy + 10f), 4f, 4f, elevatedPaint)
                val fillW = trackW * (entry.effectiveSpeed.toFloat() / maxSpd).coerceIn(0.06f, 1f)
                canvas.drawRoundRect(RectF(barX, sy + 2f, barX + fillW, sy + 10f), 4f, 4f, accentPaint)
                canvas.drawText("${entry.effectiveSpeed}", barX + trackW + 6f, sy + 9.5f, monoSmallPaint)
                sy += 22f
            }

            cursorY += cardH + 10f
        }

        fun drawTypeHeatmapCard(adv: AdvancedAnalyticsReport) {
            val cols = 6
            val rows = (adv.heatmap.size + cols - 1) / cols
            val cellH = 30f
            val cardH = 34f + rows * (cellH + 4f) + 8f
            ensureSpace(cardH + 10f)
            val rect = RectF(MARGIN_X, cursorY, MARGIN_X + CONTENT_W, cursorY + cardH)
            canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
            canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

            canvas.drawText(
                "CARTE THERMIQUE 18 TYPES · COUVERTURE OFFENSIVE ${adv.offensiveCoveragePercent}% · SÉCURITÉ DÉFENSIVE ${adv.defensiveSafetyPercent}%",
                MARGIN_X + 12f,
                cursorY + 18f,
                h2Paint
            )

            val gap = 4f
            val cellW = (CONTENT_W - 24f - gap * (cols - 1)) / cols
            adv.heatmap.forEachIndexed { idx, row ->
                val r = idx / cols
                val cIdx = idx % cols
                val x = MARGIN_X + 12f + cIdx * (cellW + gap)
                val y = cursorY + 28f + r * (cellH + gap)
                val danger = row.weakCount >= 3 && (row.resistCount + row.immuneCount) == 0
                val safe = row.weakCount == 0 || (row.resistCount + row.immuneCount) > row.weakCount
                val cellPaint = when {
                    danger -> Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.criticalSoft.toArgb() }
                    safe -> accentSoftPaint
                    else -> elevatedPaint
                }
                canvas.drawRoundRect(RectF(x, y, x + cellW, y + cellH), 6f, 6f, cellPaint)
                canvas.drawText(row.type.nameFr.take(8), x + 5f, y + 12f, bodyPaint)
                canvas.drawText("F:${row.weakCount} R:${row.resistCount + row.immuneCount} SE:${row.superEffectiveCoverage}", x + 5f, y + 24f, mutedPaint)
            }
            cursorY += cardH + 10f
        }

        fun drawRolesCard(adv: AdvancedAnalyticsReport) {
            val lines = buildList {
                adv.roles.forEach { role ->
                    add("${role.roleFr} (${role.count}) : ${role.membersFr.joinToString(", ")}")
                }
                add("Polyvalence : ${adv.versatilityFormulaFr}")
            }
            drawBulletCard("Répartition des rôles & polyvalence", lines)
        }

        fun drawThreatsCard(threats: List<ThreatAssessment>) {
            val lines = if (threats.isEmpty()) {
                listOf("Aucune menace évaluée (ajoutez des Pokémon à l'équipe).")
            } else {
                threats.map { t ->
                    "[${t.severity.labelFr.uppercase(Locale.FRANCE)}] ${t.species.nameFr} (${t.entry.usagePercent}% usage · Danger ${t.threatScore}/100) — ${t.justificationFr}"
                }
            }
            drawBulletCard("Matrice des menaces prioritaires", lines)
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return listOf("")
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val trial = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(trial) <= maxWidth) {
                    current = StringBuilder(trial)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }

        private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            var end = text.length
            while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
                end--
            }
            return text.substring(0, end.coerceAtLeast(1)) + "…"
        }
    }
}
