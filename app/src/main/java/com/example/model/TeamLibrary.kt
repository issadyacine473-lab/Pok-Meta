package com.example.model

/** The storage layer also keeps built-in examples in the saved teams list. */
val SavedTeam.isExample: Boolean get() = id.startsWith("preset_")

class TeamLibrary(teams: List<SavedTeam>) {
    val examples = teams.filter { it.isExample }
    val personal = teams.filterNot { it.isExample }.sortedByDescending { it.lastModifiedEpochMs }

    fun search(query: String, byName: Boolean, includeExamples: Boolean): List<SavedTeam> {
        val term = query.trim()
        val source = if (includeExamples) personal + examples else personal
        val matches = source.filter { team ->
            term.isEmpty() || team.name.contains(term, true) ||
                team.archetypeTag.contains(term, true) || team.regulationId.contains(term, true) ||
                team.members.any { it.species.nameFr.contains(term, true) || it.species.slug.contains(term, true) }
        }
        return if (byName) matches.sortedBy { it.name.lowercase() } else matches
    }
}
