package tfcvillages.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Marks the Millenaire classes whose block and item checks {@link Plugin} redirects. It adds nothing itself. */
@Mixin(remap = false, targets = {
    "org.millenaire.world.AbstractTreeGenerator", "org.millenaire.world.TerrainPreparer", "org.millenaire.world.TerraformJobCompiler", "org.millenaire.world.VillageTerrainMap",
    "org.millenaire.world.BuildingPlacer", "org.millenaire.world.VillageSpawner", "org.millenaire.world.SiteValidator",
    "org.millenaire.building.placement.BlockPlacementEngine", "org.millenaire.village.VillageTerraformManager",
    "org.millenaire.village.path.VillagePathManager", "org.millenaire.village.path.PathBlockPlacer", "org.millenaire.village.NightActionHelper",
    "org.millenaire.village.PlacementSignHelper", "org.millenaire.village.panel.PanelPlacer",
    "org.millenaire.goal.impl.BuildGoal", "org.millenaire.goal.impl.BuildGoal$BuildTask", "org.millenaire.goal.impl.BuildPathGoal",
    "org.millenaire.goal.impl.BuildPathGoal$Task", "org.millenaire.goal.impl.ClearOldPathGoal", "org.millenaire.goal.impl.ClearOldPathGoal$Task",
    "org.millenaire.goal.impl.TerraformGoal", "org.millenaire.goal.impl.TerraformGoal$Task", "org.millenaire.goal.impl.WalkAndWaitTask",
    "org.millenaire.goal.gathering.GatheringTask", "org.millenaire.goal.gathering.handler.PlantingHandler",
    "org.millenaire.goal.gathering.handler.ChoppingHandler", "org.millenaire.goal.gathering.handler.SaplingPlantingHandler",
    "org.millenaire.goal.gathering.handler.FlowerPlantingHandler", "org.millenaire.goal.gathering.handler.FishingHandler",
    "org.millenaire.goal.gathering.handler.FishingInuitHandler", "org.millenaire.goal.gathering.handler.SmeltingHandler",
    "org.millenaire.goal.gathering.handler.CocoaHarvestingHandler", "org.millenaire.goal.gathering.handler.CocoaPlantingHandler", "org.millenaire.goal.gathering.handler.BreedingHandler", "org.millenaire.goal.gathering.handler.ShearingHandler", "org.millenaire.Millenaire"
})
public abstract class EdgeMixin {
}
