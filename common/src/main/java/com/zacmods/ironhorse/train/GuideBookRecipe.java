package com.zacmods.ironhorse.train;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import com.zacmods.ironhorse.registry.ModRecipes;

/**
 * A book and a rail make a new Railway Guide. Newer Minecraft writes the finished book into an
 * ordinary shapeless recipe; on 1.20.1 a recipe's result can't carry a book's pages, so this
 * small recipe builds the book itself (see {@link GuideBook#create()}).
 */
public class GuideBookRecipe extends CustomRecipe {
	public GuideBookRecipe(ResourceLocation id, CraftingBookCategory category) {
		super(id, category);
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level) {
		int books = 0;
		int rails = 0;
		for (int slot = 0; slot < grid.getContainerSize(); slot++) {
			ItemStack stack = grid.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Items.BOOK)) {
				books++;
			} else if (stack.is(Items.RAIL)) {
				rails++;
			} else {
				return false;
			}
		}
		return books == 1 && rails == 1;
	}

	@Override
	public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
		return GuideBook.create();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 2;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess registries) {
		return GuideBook.create();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.RAILWAY_GUIDE;
	}
}
