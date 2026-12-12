package io.github.l78z.armor;

import io.github.l78z.L78ZConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public final class AshenGoldArmorItem extends ArmorItem {
    private static final ArmorMaterial MATERIAL = new AshenGoldMaterial();

    public AshenGoldArmorItem(Type type) {
        super(MATERIAL, type, new Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!L78ZConfig.SERVER.ashenGoldSetEffects()) {
            return;
        }
        tooltip.add(Component.translatable("item.l78z.ashen_gold.tooltip.ward").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.l78z.ashen_gold.tooltip.damage").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.l78z.ashen_gold.tooltip.spikes").withStyle(ChatFormatting.GOLD));
    }

    private static final class AshenGoldMaterial implements ArmorMaterial {
        @Override
        public int getDurabilityForType(Type type) {
            return switch (type) {
                case HELMET -> 2400;
                case CHESTPLATE -> 3600;
                case LEGGINGS -> 3300;
                case BOOTS -> 2800;
            };
        }

        @Override
        public int getDefenseForType(Type type) {
            return switch (type) {
                case HELMET -> 3;
                case CHESTPLATE -> 7;
                case LEGGINGS -> 5;
                case BOOTS -> 2;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return ArmorMaterials.GOLD.getEnchantmentValue();
        }

        @Override
        public SoundEvent getEquipSound() {
            return ArmorMaterials.GOLD.getEquipSound();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return ArmorMaterials.GOLD.getRepairIngredient();
        }

        @Override
        public String getName() {
            return "l78z:ashen_gold";
        }

        @Override
        public float getToughness() {
            return 1.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
}
