package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.engine.*
import com.example.model.*
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.theme.PokeMetaTheme
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Duel(state:AnalyzerUiState) {
    if(state.members.isEmpty())return
    val colors=PokeMetaTheme.colors
    val opponents=remember(state.members,state.activeRegulation,state.savedTeams) {
        (state.savedTeams.filter { it.regulationId==state.activeRegulation.id }.flatMap { it.members }+state.members).distinct()
    }
    var open by remember { mutableStateOf(false) }
    var left by remember(state.members) { mutableIntStateOf(0) }
    var right by remember(opponents) { mutableIntStateOf(opponents.lastIndex) }
    var mine by remember { mutableStateOf(Side()) }
    var theirs by remember { mutableStateOf(Side()) }
    var critical by remember { mutableStateOf(false) }
    val a=state.members[left]; val b=opponents[right]
    val c=state.analysis.context.copy(player=mine.copy(wind=state.tailwindActive),
        opponent=theirs.copy(wind=state.opponentWind),critical=critical)
    PokeMetaBentoCard(contentPadding=PaddingValues(14.dp)) {
        TextButton(onClick={open=!open}) { Text("Comparer les dégâts et l’ordre des attaques") }
        if(open) {
            Text("Équipe active face aux fiches du même règlement. Appuyez pour changer de Pokémon.",color=colors.textSecondary)
            Row(Modifier.horizontalScroll(rememberScrollState())){
                TextButton(onClick={left=(left+1)%state.members.size}) { Text(a.species.nameFr+" ›") }
                TextButton(onClick={right=(right+1)%opponents.size}) { Text("contre "+b.species.nameFr+" ›") }
            }
            Conditions("Allié",mine){mine=it}
            Conditions("Adversaire",theirs){theirs=it}
            TextButton(onClick={critical=!critical}){Text(if(critical)"Coup critique ✓" else "Coup normal")}
            val result by produceState("Calcul…",a,b,c) {
                value=withContext(Dispatchers.Default) {
                    buildString {
                        fun attacks(user:TeamMember,target:TeamMember,ctx:BattleContext){
                            val stats=Stats.raw(user,ctx.rules)
                            appendLine(user.species.nameFr+" · PV / Atq / Déf / Atq Spé / Déf Spé / Vit")
                            appendLine(stats.values().joinToString(" / ")+" · Vit. effective "+TurnOrder.speed(user,ctx).first)
                            for(name in user.moves){
                                val x=Catalog.move(name,ctx.rules)
                                if(x==null){appendLine("$name · inconnue");continue}
                                if(x.category==MoveCategory.STATUS){appendLine(x.nameFr+" · statut");continue}
                                val damage=DamageEngine.range(user,target,x,ctx)
                                appendLine(x.nameFr+" · "+(damage?.label() ?: "calcul incomplet"))
                                val order=target.moves.mapNotNull { Catalog.move(it,ctx.rules) }.groupBy { TurnOrder.compare(user,target,ctx,x,it) }
                                order.forEach { (cmp,moves) ->
                                    appendLine((if(cmp==0)"Égalité avec " else if(cmp>0)"Avant " else "Après ")+moves.joinToString { it.nameFr })
                                }
                            }
                        }
                        attacks(a,b,c);attacks(b,a,c.reversed())
                    }
                }
            }
            Text(result,color=colors.textPrimary,style=MaterialTheme.typography.bodySmall)
            Text("Jets indépendants à PV pleins, effets déclenchés et variations de terrain entre deux tours exclus. Ordre hors déclenchements aléatoires.",color=colors.textSecondary)
        }
    }
}

@Composable
private fun Conditions(label:String,s:Side,set:(Side)->Unit) {
    Text(label,color=PokeMetaTheme.colors.textPrimary)
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        TextButton(onClick={set(s.copy(paralysis=!s.paralysis,burned=false))}) {Text("Paralysie"+if(s.paralysis)" ✓" else "")}
        TextButton(onClick={set(s.copy(burned=!s.burned,paralysis=false))}) {Text("Brûlure"+if(s.burned)" ✓" else "")}
        TextButton(onClick={set(s.copy(reflect=!s.reflect))}) {Text("Protection"+if(s.reflect)" ✓" else "")}
        TextButton(onClick={set(s.copy(lightScreen=!s.lightScreen))}) {Text("Mur Lumière"+if(s.lightScreen)" ✓" else "")}
        TextButton(onClick={set(s.copy(itemLost=!s.itemLost))}) {Text("Objet perdu"+if(s.itemLost)" ✓" else "")}
        StatKey.entries.drop(1).forEach { k ->
            val n=s.stages.values()[k.ordinal]
            TextButton(onClick={set(s.copy(stages=s.stages.values().toMutableList().apply {
                this.set(k.ordinal, if(n==6)-6 else n+1)
            }.spread()))}) {Text(k.labelFr+" "+n)}
        }
        TextButton(onClick={set(Side())}) {Text("Réinitialiser")}
    }
}
