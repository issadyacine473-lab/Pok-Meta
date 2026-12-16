package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LogoStyle
import com.example.ui.theme.BentoSubCardShape
import com.example.ui.theme.LocalDisplay
import com.example.ui.theme.PokeMetaTheme

private val LogoStyle.crest get() = when (this) {
    LogoStyle.ORIGINAL -> R.drawable.pm_crest
    LogoStyle.LIME -> R.drawable.pm_crest_lime
    LogoStyle.SEPIA -> R.drawable.pm_crest_sepia
}

@Composable
private fun Wordmark(style: LogoStyle, dark: Boolean, modifier: Modifier = Modifier) {
    val ink = when {
        dark -> Color(0xFFF9FAFB)
        style == LogoStyle.LIME -> Color(0xFF41305C)
        style == LogoStyle.SEPIA -> Color(0xFF361F26)
        else -> Color(0xFF0B2026)
    }
    val accent = when (style) {
        LogoStyle.ORIGINAL -> if (dark) Color(0xFFD4A2F7) else colorResource(R.color.pm_violet)
        LogoStyle.LIME -> if (dark) colorResource(R.color.pm_lime) else colorResource(R.color.pm_slate)
        LogoStyle.SEPIA -> if (dark) Color(0xFFE1C7CE) else colorResource(R.color.pm_sepia)
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        Image(painterResource(R.drawable.pm_poke), null, Modifier.weight(1f).aspectRatio(410f / 145f),
            colorFilter = ColorFilter.tint(ink))
        Image(painterResource(R.drawable.pm_meta), null, Modifier.weight(1f).aspectRatio(410f / 145f),
            colorFilter = ColorFilter.tint(accent))
    }
}

@Composable
internal fun PokeMetaBrand(
    modifier: Modifier = Modifier,
    style: LogoStyle = LocalDisplay.current.logo
) {
    val dark = PokeMetaTheme.colors.isDark
    val lime = style == LogoStyle.LIME
    Row(
        modifier.semantics { contentDescription = "PokéMeta" }.widthIn(max = 152.dp)
            .then(if (lime) Modifier.background(colorResource(R.color.pm_lime), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Image(painterResource(style.crest), null, Modifier.size(29.dp, 38.dp).testTag("crest_${style.name}"))
        Wordmark(style, dark && !lime, Modifier.weight(1f))
    }
}

@Composable
internal fun StackedLogo(style: LogoStyle, modifier: Modifier = Modifier) {
    val dark = PokeMetaTheme.colors.isDark
    val useDarkInk = dark && style != LogoStyle.LIME
    val background = when {
        style == LogoStyle.LIME -> colorResource(R.color.pm_lime)
        dark -> Color.Transparent
        style == LogoStyle.SEPIA -> Color.White
        else -> Color(0xFFFBFAF8)
    }
    Column(
        modifier
            .then(if (background != Color.Transparent) Modifier.background(background, BentoSubCardShape) else Modifier)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Image(painterResource(style.crest), null, Modifier.fillMaxWidth().aspectRatio(836f / 1077f))
        Wordmark(style, dark = useDarkInk, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun LogoPicker(current: LogoStyle, onChange: (LogoStyle) -> Unit) {
    val c = PokeMetaTheme.colors
    Text("Logo dans l’appli", style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
    Row(Modifier.fillMaxWidth().selectableGroup().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LogoStyle.entries.forEach { style ->
            val selected = current == style
            val tileBg = when {
                style == LogoStyle.LIME -> colorResource(R.color.pm_lime)
                c.isDark -> c.surfaceCard
                style == LogoStyle.SEPIA -> Color.White
                else -> Color(0xFFFBFAF8)
            }
            Column(
                Modifier.weight(1f).clip(BentoSubCardShape)
                    .selectable(selected, role = Role.RadioButton) { onChange(style) }
                    .testTag("logo_${style.name}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth().height(124.dp)
                    .border(if (selected) 2.dp else 1.dp,
                        if (selected) c.textPrimary else c.hairline, BentoSubCardShape)
                    .background(tileBg, BentoSubCardShape),
                    contentAlignment = Alignment.Center) {
                    StackedLogo(style, Modifier.width(82.dp))
                    if (selected) Icon(Icons.Filled.CheckCircle, null,
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(17.dp),
                        tint = if (style == LogoStyle.LIME) Color(0xFF111113) else c.textPrimary)
                }
                Text(style.title, modifier = Modifier.padding(vertical = 7.dp), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge, color = if (selected) c.textPrimary else c.textSecondary)
            }
        }
    }
}
