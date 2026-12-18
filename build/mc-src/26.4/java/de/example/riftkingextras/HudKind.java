package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The HUDs that can be moved and resized in the HUD editor. */
enum HudKind {
    TRACKER("Move tracker HUD"),
    TIMEWARP("Move Timewarp HUD"),
    SCOREBOARD("Move scoreboard HUD"),
    INVENTORY("Move inventory HUD"),
    MUSIC("Move music HUD"),
    SOCIAL("Move Social XP HUD"),
    RACE("Move race HUD"),
    STALK("Move stalking HUD"),
    RACE_GRAPH("Move race graph HUD"),
    PET("Move companion"),
    FARMING("Move farming HUD"),
    SLAYER("Move slayer HUD"),
    MINING("Move mining HUD"),
    FISHING("Move fishing HUD"),
    DSCORE("Move dungeon score HUD"),
    DMAP("Move dungeon map"),
    INFO("Move info HUD");

    final String title;

    HudKind(String title) {
        this.title = title;
    }

    int x() {
        return switch (this) {
            case TRACKER -> RkeConfig.hudX;
            case TIMEWARP -> RkeConfig.twX;
            case SCOREBOARD -> ScoreboardConfig.x;
            case INVENTORY -> RkeConfig.invX;
            case MUSIC -> MusicConfig.x;
            case SOCIAL -> RkeConfig.socX;
            case RACE -> RaceConfig.x;
            case STALK -> StalkConfig.x;
            case RACE_GRAPH -> RaceConfig.gx;
            case PET -> MiscConfig.petX;
            case FARMING -> MiscConfig.farmX;
            case SLAYER -> MiscConfig.slayerX;
            case MINING -> MiscConfig.miningX;
            case FISHING -> MiscConfig.fishingX;
            case DSCORE -> MiscConfig.dscoreX;
            case DMAP -> MiscConfig.dmapX;
            case INFO -> MiscConfig.infoX;
        };
    }

    int y() {
        return switch (this) {
            case TRACKER -> RkeConfig.hudY;
            case TIMEWARP -> RkeConfig.twY;
            case SCOREBOARD -> ScoreboardConfig.y;
            case INVENTORY -> RkeConfig.invY;
            case MUSIC -> MusicConfig.y;
            case SOCIAL -> RkeConfig.socY;
            case RACE -> RaceConfig.y;
            case STALK -> StalkConfig.y;
            case RACE_GRAPH -> RaceConfig.gy;
            case PET -> MiscConfig.petY;
            case FARMING -> MiscConfig.farmY;
            case SLAYER -> MiscConfig.slayerY;
            case MINING -> MiscConfig.miningY;
            case FISHING -> MiscConfig.fishingY;
            case DSCORE -> MiscConfig.dscoreY;
            case DMAP -> MiscConfig.dmapY;
            case INFO -> MiscConfig.infoY;
        };
    }

    float scale() {
        return switch (this) {
            case TRACKER -> RkeConfig.hudScale;
            case TIMEWARP -> RkeConfig.twScale;
            case SCOREBOARD -> ScoreboardConfig.scale;
            case INVENTORY -> RkeConfig.invScale;
            case MUSIC -> MusicConfig.scale;
            case SOCIAL -> RkeConfig.socScale;
            case RACE -> RaceConfig.scale;
            case STALK -> StalkConfig.scale;
            case RACE_GRAPH -> RaceConfig.gscale;
            case PET -> MiscConfig.petScale;
            case FARMING -> MiscConfig.farmScale;
            case SLAYER -> MiscConfig.slayerScale;
            case MINING -> MiscConfig.miningScale;
            case FISHING -> MiscConfig.fishingScale;
            case DSCORE -> MiscConfig.dscoreScale;
            case DMAP -> MiscConfig.dmapScale;
            case INFO -> MiscConfig.infoScale;
        };
    }

    void setX(int v) {
        switch (this) {
            case TRACKER -> RkeConfig.hudX = v;
            case TIMEWARP -> RkeConfig.twX = v;
            case SCOREBOARD -> ScoreboardConfig.x = v;
            case INVENTORY -> RkeConfig.invX = v;
            case MUSIC -> MusicConfig.x = v;
            case SOCIAL -> RkeConfig.socX = v;
            case RACE -> RaceConfig.x = v;
            case STALK -> StalkConfig.x = v;
            case RACE_GRAPH -> RaceConfig.gx = v;
            case PET -> MiscConfig.petX = v;
            case FARMING -> MiscConfig.farmX = v;
            case SLAYER -> MiscConfig.slayerX = v;
            case MINING -> MiscConfig.miningX = v;
            case FISHING -> MiscConfig.fishingX = v;
            case DSCORE -> MiscConfig.dscoreX = v;
            case DMAP -> MiscConfig.dmapX = v;
            case INFO -> MiscConfig.infoX = v;
        }
    }

    void setY(int v) {
        switch (this) {
            case TRACKER -> RkeConfig.hudY = v;
            case TIMEWARP -> RkeConfig.twY = v;
            case SCOREBOARD -> ScoreboardConfig.y = v;
            case INVENTORY -> RkeConfig.invY = v;
            case MUSIC -> MusicConfig.y = v;
            case SOCIAL -> RkeConfig.socY = v;
            case RACE -> RaceConfig.y = v;
            case STALK -> StalkConfig.y = v;
            case RACE_GRAPH -> RaceConfig.gy = v;
            case PET -> MiscConfig.petY = v;
            case FARMING -> MiscConfig.farmY = v;
            case SLAYER -> MiscConfig.slayerY = v;
            case MINING -> MiscConfig.miningY = v;
            case FISHING -> MiscConfig.fishingY = v;
            case DSCORE -> MiscConfig.dscoreY = v;
            case DMAP -> MiscConfig.dmapY = v;
            case INFO -> MiscConfig.infoY = v;
        }
    }

    void setScale(float v) {
        switch (this) {
            case TRACKER -> RkeConfig.hudScale = v;
            case TIMEWARP -> RkeConfig.twScale = v;
            case SCOREBOARD -> ScoreboardConfig.scale = v;
            case INVENTORY -> RkeConfig.invScale = v;
            case MUSIC -> MusicConfig.scale = v;
            case SOCIAL -> RkeConfig.socScale = v;
            case RACE -> RaceConfig.scale = v;
            case STALK -> StalkConfig.scale = v;
            case RACE_GRAPH -> RaceConfig.gscale = v;
            case PET -> MiscConfig.petScale = v;
            case FARMING -> MiscConfig.farmScale = v;
            case SLAYER -> MiscConfig.slayerScale = v;
            case MINING -> MiscConfig.miningScale = v;
            case FISHING -> MiscConfig.fishingScale = v;
            case DSCORE -> MiscConfig.dscoreScale = v;
            case DMAP -> MiscConfig.dmapScale = v;
            case INFO -> MiscConfig.infoScale = v;
        }
    }

    int scaledWidth() {
        return switch (this) {
            case TRACKER -> TrackerHud.scaledWidth();
            case TIMEWARP -> TimewarpHud.scaledWidth();
            case SCOREBOARD -> ScoreboardHud.scaledWidth();
            case INVENTORY -> InventoryHud.scaledWidth();
            case MUSIC -> MusicHud.scaledWidth();
            case SOCIAL -> SocialHud.scaledWidth();
            case RACE -> RaceHud.scaledWidth();
            case STALK -> StalkHud.scaledWidth();
            case RACE_GRAPH -> RaceGraphHud.scaledWidth();
            case PET -> Companion.scaledWidth();
            case FARMING -> FarmingHud.scaledWidth();
            case SLAYER -> SlayerHelper.scaledWidth();
            case MINING -> MiningHelpers.scaledWidth();
            case FISHING -> FishingHelper.scaledWidth();
            case DSCORE -> DungeonScore.scaledWidth();
            case DMAP -> DungeonMapHud.scaledSize();
            case INFO -> InfoBar.scaledWidth();
        };
    }

    int scaledHeight() {
        return switch (this) {
            case TRACKER -> TrackerHud.scaledHeight();
            case TIMEWARP -> TimewarpHud.scaledHeight();
            case SCOREBOARD -> ScoreboardHud.scaledHeight();
            case INVENTORY -> InventoryHud.scaledHeight();
            case MUSIC -> MusicHud.scaledHeight();
            case SOCIAL -> SocialHud.scaledHeight();
            case RACE -> RaceHud.scaledHeight();
            case STALK -> StalkHud.scaledHeight();
            case RACE_GRAPH -> RaceGraphHud.scaledHeight();
            case PET -> Companion.scaledHeight();
            case FARMING -> FarmingHud.scaledHeight();
            case SLAYER -> SlayerHelper.scaledHeight();
            case MINING -> MiningHelpers.scaledHeight();
            case FISHING -> FishingHelper.scaledHeight();
            case DSCORE -> DungeonScore.scaledHeight();
            case DMAP -> DungeonMapHud.scaledSize();
            case INFO -> InfoBar.scaledHeight();
        };
    }

    /** A negative position means "default": scoreboard right side, inventory bottom center, others top left. */
    int clampX(int screenW, int x) {
        if (x < 0) {
            int pos = this == INVENTORY ? (screenW - scaledWidth()) / 2 : screenW - scaledWidth() - 6;
            return Math.max(0, pos);
        }
        return Math.max(0, Math.min(x, screenW - scaledWidth()));
    }

    int clampY(int screenH, int y) {
        if (y < 0) {
            int pos = this == INVENTORY ? screenH - scaledHeight() - 2 : this == PET ? screenH - scaledHeight() - 48 : (screenH - scaledHeight()) / 2;
            return Math.max(0, pos);
        }
        return Math.max(0, Math.min(y, screenH - scaledHeight()));
    }

    void draw(GuiGraphicsExtractor g, int x, int y) {
        switch (this) {
            case TRACKER -> TrackerHud.draw(g, x, y);
            case TIMEWARP -> TimewarpHud.draw(g, x, y);
            case SCOREBOARD -> ScoreboardHud.draw(g, x, y);
            case INVENTORY -> InventoryHud.draw(g, x, y);
            case MUSIC -> MusicHud.draw(g, x, y);
            case SOCIAL -> SocialHud.draw(g, x, y);
            case RACE -> RaceHud.draw(g, x, y);
            case STALK -> StalkHud.draw(g, x, y);
            case RACE_GRAPH -> RaceGraphHud.draw(g, x, y);
            case PET -> Companion.draw(g, x, y);
            case FARMING -> FarmingHud.draw(g, x, y);
            case SLAYER -> SlayerHelper.draw(g, x, y);
            case MINING -> MiningHelpers.draw(g, x, y);
            case FISHING -> FishingHelper.draw(g, x, y);
            case DSCORE -> DungeonScore.draw(g, x, y);
            case DMAP -> DungeonMapHud.draw(g, x, y);
            case INFO -> InfoBar.draw(g, x, y);
        }
    }

    void reset() {
        switch (this) {
            case TRACKER -> {
                RkeConfig.hudX = 8;
                RkeConfig.hudY = 8;
                RkeConfig.hudScale = 1.0f;
            }
            case TIMEWARP -> {
                RkeConfig.twX = 8;
                RkeConfig.twY = 130;
                RkeConfig.twScale = 1.0f;
            }
            case SCOREBOARD -> {
                ScoreboardConfig.x = -1;
                ScoreboardConfig.y = -1;
                ScoreboardConfig.scale = 1.0f;
            }
            case INVENTORY -> {
                RkeConfig.invX = -1;
                RkeConfig.invY = -1;
                RkeConfig.invScale = 1.0f;
            }
            case MUSIC -> {
                MusicConfig.x = -1;
                MusicConfig.y = 8;
                MusicConfig.scale = 1.0f;
            }
            case SOCIAL -> {
                RkeConfig.socX = -1;
                RkeConfig.socY = 150;
                RkeConfig.socScale = 1.0f;
            }
            case RACE -> {
                RaceConfig.x = 8;
                RaceConfig.y = 190;
                RaceConfig.scale = 1.0f;
            }
            case STALK -> {
                StalkConfig.x = -1;
                StalkConfig.y = 260;
                StalkConfig.scale = 1.0f;
            }
            case RACE_GRAPH -> {
                RaceConfig.gx = 8;
                RaceConfig.gy = 260;
                RaceConfig.gscale = 1.0f;
            }
            case PET -> {
                MiscConfig.petX = -1;
                MiscConfig.petY = -1;
                MiscConfig.petScale = 1.0f;
            }
            case FARMING -> {
                MiscConfig.farmX = 8;
                MiscConfig.farmY = 200;
                MiscConfig.farmScale = 1.0f;
            }
            case SLAYER -> {
                MiscConfig.slayerX = -1;
                MiscConfig.slayerY = 60;
                MiscConfig.slayerScale = 1.0f;
            }
            case MINING -> {
                MiscConfig.miningX = -1;
                MiscConfig.miningY = 200;
                MiscConfig.miningScale = 1.0f;
            }
            case FISHING -> {
                MiscConfig.fishingX = 8;
                MiscConfig.fishingY = 60;
                MiscConfig.fishingScale = 1.0f;
            }
            case DSCORE -> {
                MiscConfig.dscoreX = -1;
                MiscConfig.dscoreY = 40;
                MiscConfig.dscoreScale = 1.0f;
            }
            case DMAP -> {
                MiscConfig.dmapX = 8;
                MiscConfig.dmapY = 8;
                MiscConfig.dmapScale = 1.0f;
            }
            case INFO -> {
                MiscConfig.infoX = -1;
                MiscConfig.infoY = 140;
                MiscConfig.infoScale = 1.0f;
            }
        }
    }
}
