package io.github.l78z;

import io.github.l78z.armor.AshenGoldArmorItem;
import io.github.l78z.armor.AshenGoldRecipe;
import io.github.l78z.blade.GamblersBladeItem;
import io.github.l78z.blade.GamblersBladeRecipe;
import io.github.l78z.combat.DualSwordNetwork;
import io.github.l78z.combat.SwordCaseNetwork;
import io.github.l78z.potion.StarGatePotionItem;
import io.github.l78z.storage.PersonalStorageNetwork;
import io.github.l78z.undying.UndyingArmorRecipe;
import io.github.l78z.worldgen.AmplifiedBiomeSource;
import io.github.l78z.worldgen.AmplifiedChunkGenerator;
import io.github.l78z.worldgen.AmplifiedDepression;
import io.github.l78z.worldgen.AmplifiedRegion;
import io.github.l78z.worldgen.VariantRegions;
import io.github.l78z.worldgen.VariantTerrain;
import io.github.l78z.worldgen.DepressionCut;
import io.github.l78z.worldgen.TerrainBlend;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod(L78Z.ID)
public final class L78Z {
    public static final String ID = "l78z";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    public static final RegistryObject<Item> GAMBLERS_BLADE =
            ITEMS.register("gamblers_blade", GamblersBladeItem::new);
    public static final RegistryObject<Item> ASHEN_GOLD_HELMET =
            ITEMS.register("ashen_gold_helmet", () -> new AshenGoldArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> ASHEN_GOLD_CHESTPLATE =
            ITEMS.register("ashen_gold_chestplate", () -> new AshenGoldArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> ASHEN_GOLD_LEGGINGS =
            ITEMS.register("ashen_gold_leggings", () -> new AshenGoldArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> ASHEN_GOLD_BOOTS =
            ITEMS.register("ashen_gold_boots", () -> new AshenGoldArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> STAR_GATE_POTION =
            ITEMS.register("star_gate_potion", StarGatePotionItem::new);

    public L78Z(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::registerContent);
        L78ZConfig.register(context);
        DualSwordNetwork.register();
        PersonalStorageNetwork.register();
        SwordCaseNetwork.register();
    }

    private void registerContent(RegisterEvent event) {
        event.register(Registries.CREATIVE_MODE_TAB, id("main"), () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.l78z.main"))
                .icon(Items.NETHER_STAR::getDefaultInstance)
                .displayItems((parameters, output) -> {
                    output.accept(GAMBLERS_BLADE.get());
                    output.accept(ASHEN_GOLD_HELMET.get());
                    output.accept(ASHEN_GOLD_CHESTPLATE.get());
                    output.accept(ASHEN_GOLD_LEGGINGS.get());
                    output.accept(ASHEN_GOLD_BOOTS.get());
                    output.accept(STAR_GATE_POTION.get());
                })
                .build());
        event.register(Registries.RECIPE_SERIALIZER, id("undying_armor"), () -> UndyingArmorRecipe.SERIALIZER);
        event.register(Registries.RECIPE_SERIALIZER, id("gamblers_blade"), () -> GamblersBladeRecipe.SERIALIZER);
        event.register(Registries.RECIPE_SERIALIZER, id("ashen_gold_armor"), () -> AshenGoldRecipe.SERIALIZER);
        event.register(Registries.CHUNK_GENERATOR,
                entries -> entries.register(id("overworld"), AmplifiedChunkGenerator.CODEC));
        event.register(Registries.BIOME_SOURCE,
                entries -> entries.register(id("amplified_regions"), AmplifiedBiomeSource.CODEC));
        event.register(Registries.DENSITY_FUNCTION_TYPE, entries -> {
            entries.register(id("amplified_region"), AmplifiedRegion.CODEC.codec());
            entries.register(id("amplified_depression"), AmplifiedDepression.CODEC.codec());
            entries.register(id("variant_regions"), VariantRegions.CODEC.codec());
            entries.register(id("variant_terrain"), VariantTerrain.CODEC.codec());
            entries.register(id("depression_cut"), DepressionCut.CODEC.codec());
            entries.register(id("terrain_blend"), TerrainBlend.CODEC.codec());
        });
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
