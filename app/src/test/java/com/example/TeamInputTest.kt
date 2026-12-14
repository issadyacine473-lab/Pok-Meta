package com.example

import android.util.Base64
import com.example.data.TeamStorageRepository
import com.example.data.TrainerAvatarCatalog
import com.example.engine.ShowdownParser
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TeamInputTest {
    private val team = TeamStorageRepository.defaultChampionsPreset()

    private fun encoded(json: String) = Base64.encodeToString(
        json.encodeToByteArray(), Base64.URL_SAFE or Base64.NO_WRAP
    )

    private fun share(vararg members: JSONObject) =
        encoded(JSONObject().put("p", JSONArray(members.toList())).toString())

    private fun latias() = JSONObject().put("s", "latias")

    @Test
    fun acceptsFullTeamAndManualCodesButOnlyTeamLinksForExternalIntents() {
        val link = ShowdownParser.encodeShareLink(team.name, team.regulationId, team.members)
        val bare = link.substringAfter("?code=")
        assertTrue(ShowdownParser.isTeamLink(link))
        assertFalse(ShowdownParser.isTeamLink(bare))
        assertEquals(6, ShowdownParser.decodeShareLink(link)?.third?.size)
        assertEquals(team.name, ShowdownParser.decodeShareLink(bare)?.first)
        assertNull(ShowdownParser.decodeShareLink("https://example.org/?code=$bare"))
        assertNull(ShowdownParser.decodeShareLink("$link&extra=value"))
        assertNull(ShowdownParser.decodeShareLink("A".repeat(131073)))
    }

    @Test
    fun rejectsInvalidRosterOrFieldsAsAWhole() {
        assertNull(ShowdownParser.decodeShareLink(share()))
        assertNull(ShowdownParser.decodeShareLink(share(*Array(7) { latias() })))
        for (invalid in listOf(
            latias().put("l", 101), latias().put("l", "50"),
            latias().put("iv", JSONArray(listOf(31, 31, 31, 31, 31, 32))),
            latias().put("m", JSONArray(List(5) { "Protect" })),
            latias().put("nk", "Nom\nDeuxième ligne"),
            JSONObject().put("s", "unknown-species")
        )) {
            assertNull(ShowdownParser.decodeShareLink(share(latias(), invalid)))
        }
    }

    @Test
    fun rejectsInvalidEnvelopesAndUnsupportedVersions() {
        val valid = JSONObject().put("p", JSONArray().put(latias()))
        assertNull(ShowdownParser.decodeShareLink(encoded(valid.toString() + "{}")))
        assertNull(ShowdownParser.decodeShareLink(encoded(valid.put("v", 3).toString())))
        val nested = (1..10).fold(JSONArray()) { child, _ -> JSONArray().put(child) }
        assertNull(ShowdownParser.decodeShareLink(encoded(valid.put("v", 2).put("extra", nested).toString())))
    }

    @Test
    fun preservesOfflineSnapshotsWithoutTrustingThemOverLocalData() {
        val local = team.members.first().species
        val remote = local.copy(slug = "offline-form", id = 10001, isDataComplete = true)
        val snap = TeamStorageRepository.serializeSpeciesSnapshot(remote)
        val result = ShowdownParser.decodeShareLink(share(
            JSONObject().put("s", local.slug).put("snap", snap),
            JSONObject().put("s", remote.slug).put("snap", snap)
        ))!!.third
        assertEquals(local.id, result[0].species.id)
        assertEquals(remote.id, result[1].species.id)
        assertFalse(result[1].species.isDataComplete)
    }

    @Test
    fun oversizedPasteNeverCallsSpeciesResolver() {
        val result = ShowdownParser.parsePokepasteDetailed("A".repeat(32769)) { error("Unexpected lookup") }
        assertTrue(result.members.isEmpty())
        assertTrue(result.warnings.isNotEmpty())
    }

    @Test
    fun avatarsAcceptOnlyCatalogSources() {
        val catalog = TrainerAvatarCatalog
        val pokemon = catalog.pokemonAvatarUrl(445)
        assertEquals(pokemon, catalog.trustedAvatarUrl("pokemon", pokemon))
        assertEquals(catalog.trainerUrl("red"), catalog.trustedAvatarUrl("trainer", catalog.trainerUrl("red")))
        for (input in listOf("https://example.org/445.png", "$pokemon?extra", "content://example.org/445.png")) {
            assertEquals(catalog.DEFAULT_TRAINER.url, catalog.trustedAvatarUrl("pokemon", input))
        }
    }
}
