package app.keepwell.core

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every model name the game can ask for has a GLB in the assets, so no building or site draws as nothing. */
class ModelsTest {
    private val dir = File("src/main/assets/models")

    private fun missing(names: Collection<String>) = names.distinct().filterNot { File(dir, "$it.glb").exists() }

    @Test fun everyBuildingLevelAndLookHasAModel() {
        val names = Models.buildingModels()
        assertTrue("no models found under ${dir.absolutePath}", dir.isDirectory)
        assertTrue("missing: ${missing(names)}", missing(names).isEmpty())
    }

    @Test fun everyCampaignSiteAndUnitHasAModel() {
        val sites = Campaign.TARGETS.flatMap { t -> t.sites.flatMap { s -> (0..2).map { Models.look(s.model, it) } } }
        val units = UnitKind.entries.map { Models.unit(it) } + listOf("ground", "field", Outposts.MODEL) + Models.wallModels() + Models.villagerModels()
        assertTrue("missing: ${missing(sites + units)}", missing(sites + units).isEmpty())
    }

    @Test fun levelsMapToTheirOwnModels() {
        assertTrue(Models.model(Kind.House, 3) == "house_3")
        assertTrue(Models.model(Kind.Barracks, 5) == "barracks_3")
        assertTrue(Models.model(Kind.TimberYard, 2) == "timberyard_2")
        assertTrue(Models.model(Kind.Loft, 1) == "loft")
    }
}
