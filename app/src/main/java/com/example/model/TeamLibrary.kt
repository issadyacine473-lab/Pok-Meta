package com.example.model

/** The storage layer also keeps built-in examples in the saved teams list. */
val SavedTeam.isExample: Boolean get() = id.startsWith("preset_")

class TeamLibrary(teams: List<SavedTeam>) {
    val examples = teams.filter { it.isExample }
    val personal = teams.filterNot { it.isExample }.sortedWith(
        compareByDescending<SavedTeam> { it.pinned }.thenByDescending { it.lastModifiedEpochMs }
    )

    val discover by lazy { examples + com.example.data.DiscoveryCatalog.extra }

    fun search(query: String, byName: Boolean, includeExamples: Boolean): List<SavedTeam> {
        val term = query.trim()
        val source = if (includeExamples) personal + discover else personal
        val matches = source.filter { team ->
            term.isEmpty() || team.name.contains(term, true) ||
                team.archetypeTag.contains(term, true) || team.regulationId.contains(term, true) ||
                team.members.any { it.species.nameFr.contains(term, true) || it.species.slug.contains(term, true) }
        }
        return if (byName) matches.sortedBy { it.name.lowercase() } else matches
    }
}


fun List<SavedTeam>.togglePin(id: String): List<SavedTeam> {
    val target = firstOrNull { it.id == id && !it.isExample } ?: return this
    return map { it.copy(pinned = it.id == id && !target.pinned) }
}

fun List<TeamMember>.moveMember(uid: String, to: Int): List<TeamMember> {
    val from = indexOfFirst { it.uid == uid }
    if (from < 0 || to !in indices || from == to) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}
