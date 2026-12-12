package io.github.l78z.armor;

import io.github.l78z.L78Z;
import io.github.l78z.recipe.TemplateFreeSmithingRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;

public record AshenGoldRecipe(ResourceLocation id) implements TemplateFreeSmithingRecipe {
    public static final RecipeSerializer<AshenGoldRecipe> SERIALIZER =
            TemplateFreeSmithingRecipe.serializer(AshenGoldRecipe::new);

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        ItemStack gold = input.getItem(SmithingMenu.BASE_SLOT);
        if (!isBaseIngredient(gold)) {
            return ItemStack.EMPTY;
        }
        ItemStack upgraded = switch (((ArmorItem) gold.getItem()).getType()) {
            case HELMET -> L78Z.ASHEN_GOLD_HELMET.get().getDefaultInstance();
            case CHESTPLATE -> L78Z.ASHEN_GOLD_CHESTPLATE.get().getDefaultInstance();
            case LEGGINGS -> L78Z.ASHEN_GOLD_LEGGINGS.get().getDefaultInstance();
            case BOOTS -> L78Z.ASHEN_GOLD_BOOTS.get().getDefaultInstance();
        };
        if (gold.hasTag()) {
            upgraded.setTag(gold.getTag().copy());
        }
        upgraded.setDamageValue(Math.round((float) gold.getDamageValue() / gold.getMaxDamage() * upgraded.getMaxDamage()));
        return upgraded;
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.is(Items.GOLDEN_HELMET) || stack.is(Items.GOLDEN_CHESTPLATE)
                || stack.is(Items.GOLDEN_LEGGINGS) || stack.is(Items.GOLDEN_BOOTS);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.is(Items.NETHERITE_INGOT);
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
