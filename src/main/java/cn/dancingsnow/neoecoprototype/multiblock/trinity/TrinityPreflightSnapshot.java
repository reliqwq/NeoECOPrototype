package cn.dancingsnow.neoecoprototype.multiblock.trinity;

/** One read-only Trinity preflight shared by every line of a status refresh. */
public record TrinityPreflightSnapshot(TrinityTaskReadiness readiness,
                                       TrinityPatternCheck pattern,
                                       TrinityResourceCheck resource) {
}
