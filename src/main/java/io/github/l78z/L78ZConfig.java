package io.github.l78z;

import io.github.l78z.storage.PersonalStorage;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.commons.lang3.tuple.Pair;

public final class L78ZConfig {
    private static final Pair<Server, ForgeConfigSpec> SERVER_CONFIG = new ForgeConfigSpec.Builder().configure(Server::new);
    private static final Pair<Client, ForgeConfigSpec> CLIENT_CONFIG = new ForgeConfigSpec.Builder().configure(Client::new);
    public static final Server SERVER = SERVER_CONFIG.getLeft();
    public static final Client CLIENT = CLIENT_CONFIG.getLeft();
    private static final ForgeConfigSpec SERVER_SPEC = SERVER_CONFIG.getRight();
    private static final ForgeConfigSpec CLIENT_SPEC = CLIENT_CONFIG.getRight();

    private L78ZConfig() {}

    static void register(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
        context.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }

    private static <T> T read(ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<T> value) {
        // Menus and item tooltips can be queried before joining a world or after disconnecting.
        return spec.isLoaded() ? value.get() : value.getDefault();
    }

    public static final class Server {
        private final ForgeConfigSpec.BooleanValue dualSwordsEnabled;
        private final ForgeConfigSpec.DoubleValue dualSwordCooldown;
        private final ForgeConfigSpec.IntValue shieldBlocks;
        private final ForgeConfigSpec.BooleanValue swordCaseFollowUp;
        private final ForgeConfigSpec.BooleanValue swordCaseBowTrigger;
        private final ForgeConfigSpec.IntValue maxFlyingSwords;
        private final ForgeConfigSpec.IntValue maxSpinningSwords;
        private final ForgeConfigSpec.BooleanValue undyingArmor;
        private final ForgeConfigSpec.BooleanValue crystalAllFaces;
        private final ForgeConfigSpec.BooleanValue temperUpgrades;
        private final ForgeConfigSpec.IntValue temperItemsPerTick;
        private final ForgeConfigSpec.IntValue temperHealthDeathLoss;
        private final ForgeConfigSpec.IntValue temperAttackDeathLoss;
        private final ForgeConfigSpec.IntValue gamblerLootChance;
        private final ForgeConfigSpec.BooleanValue ashenGoldSetEffects;
        private final ForgeConfigSpec.BooleanValue starGateBottling;
        private final ForgeConfigSpec.BooleanValue starGateCreatureTravel;

        private Server(ForgeConfigSpec.Builder builder) {
            builder.push("dualSwords");
            dualSwordsEnabled = builder.comment("Enable alternating attacks while holding a sword in each hand.")
                    .define("enabled", true);
            dualSwordCooldown = builder.comment("Attack cooldown multiplier. 0.5 is half of the vanilla duration.")
                    .defineInRange("cooldownMultiplier", 0.5, 0.1, 1.0);
            shieldBlocks = builder.comment("Consecutive blocked hits required to disable a player's shield. 0 disables shield breaking.")
                    .defineInRange("shieldBlocks", 4, 0, 32);
            builder.pop();

            builder.push("swordCase");
            swordCaseFollowUp = builder.comment("Allow follow-up strikes. The case can still be opened and used for storage.")
                    .define("followUpEnabled", true);
            swordCaseBowTrigger = builder.comment("Allow arrows fired from bows to trigger follow-up strikes.")
                    .define("bowTrigger", true);
            maxFlyingSwords = builder.comment("Maximum swords selected for a single volley.")
                    .defineInRange("maxFlyingSwords", PersonalStorage.SLOT_COUNT, 1, PersonalStorage.SLOT_COUNT);
            maxSpinningSwords = builder.comment("Shared maximum of flipping and flat-spinning swords in a volley. 0 disables both.")
                    .defineInRange("maxSpinningSwords", 6, 0, PersonalStorage.SLOT_COUNT);
            builder.pop();

            builder.push("undyingArmor");
            undyingArmor = builder.comment("Enable the totem smithing recipe and protection from charged armor.")
                    .define("enabled", true);
            builder.pop();

            builder.push("endCrystals");
            crystalAllFaces = builder.comment("Allow end crystals to be placed on the sides and underside of obsidian or bedrock.")
                    .define("allFaces", true);
            builder.pop();

            builder.push("bodyTemper");
            temperUpgrades = builder.comment("Allow new tempering upgrades in the inventory.")
                    .define("allowUpgrades", true);
            temperItemsPerTick = builder.comment("Maximum materials consumed per game tick while holding right-click.")
                    .defineInRange("itemsPerTick", 4, 1, 64);
            temperHealthDeathLoss = builder.comment("Apple upgrades lost on death. Each upgrade is half a heart.")
                    .defineInRange("healthDeathLoss", 1, 0, 64);
            temperAttackDeathLoss = builder.comment("Nether star upgrades lost on death. Each upgrade is 0.5 attack damage.")
                    .defineInRange("attackDeathLoss", 1, 0, 64);
            builder.pop();

            builder.push("gamblersBlade");
            gamblerLootChance = builder.comment("Chance of rolling bonus loot after a damaging hit, from 0 to 100 percent.")
                    .defineInRange("lootChancePercent", 50, 0, 100);
            builder.pop();

            builder.push("ashenGold");
            ashenGoldSetEffects = builder.comment("Enable the ward, low-health attack bonus, and spikes when wearing the full set.")
                    .define("setEffectsEnabled", true);
            builder.pop();

            builder.push("starGate");
            starGateBottling = builder.comment("Allow players to fill glass bottles from active End portals.")
                    .define("allowBottling", true);
            starGateCreatureTravel = builder.comment("Allow sneaking players to use the potion to teleport a creature.")
                    .define("allowCreatureTravel", true);
            builder.pop();
        }

        public boolean dualSwordsEnabled() { return read(SERVER_SPEC, dualSwordsEnabled); }
        public double dualSwordCooldown() { return read(SERVER_SPEC, dualSwordCooldown); }
        public int shieldBlocks() { return read(SERVER_SPEC, shieldBlocks); }
        public boolean swordCaseFollowUp() { return read(SERVER_SPEC, swordCaseFollowUp); }
        public boolean swordCaseBowTrigger() { return read(SERVER_SPEC, swordCaseBowTrigger); }
        public int maxFlyingSwords() { return read(SERVER_SPEC, maxFlyingSwords); }
        public int maxSpinningSwords() { return read(SERVER_SPEC, maxSpinningSwords); }
        public boolean undyingArmor() { return read(SERVER_SPEC, undyingArmor); }
        public boolean crystalAllFaces() { return read(SERVER_SPEC, crystalAllFaces); }
        public boolean temperUpgrades() { return read(SERVER_SPEC, temperUpgrades); }
        public int temperItemsPerTick() { return read(SERVER_SPEC, temperItemsPerTick); }
        public int temperHealthDeathLoss() { return read(SERVER_SPEC, temperHealthDeathLoss); }
        public int temperAttackDeathLoss() { return read(SERVER_SPEC, temperAttackDeathLoss); }
        public int gamblerLootChance() { return read(SERVER_SPEC, gamblerLootChance); }
        public boolean ashenGoldSetEffects() { return read(SERVER_SPEC, ashenGoldSetEffects); }
        public boolean starGateBottling() { return read(SERVER_SPEC, starGateBottling); }
        public boolean starGateCreatureTravel() { return read(SERVER_SPEC, starGateCreatureTravel); }
    }

    public static final class Client {
        private final ForgeConfigSpec.BooleanValue swordCaseWindTrails;
        private final ForgeConfigSpec.IntValue heartRows;

        private Client(ForgeConfigSpec.Builder builder) {
            builder.push("swordCase");
            swordCaseWindTrails = builder.comment("Render wind trails behind flying swords on this client.")
                    .define("windTrails", true);
            builder.pop();
            builder.push("bodyTemper");
            heartRows = builder.comment("Switch tempered health to a numeric display if the row count would exceed this value.")
                    .defineInRange("maxHeartRows", 10, 1, 20);
            builder.pop();
        }

        public boolean swordCaseWindTrails() { return read(CLIENT_SPEC, swordCaseWindTrails); }
        public int heartRows() { return read(CLIENT_SPEC, heartRows); }
    }
}
