package com.zacmods.ironhorse.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.train.GuideBookRecipe;

/** The mod's own recipe type: a book and a rail make a Railway Guide (see data/zacs_ironhorse/recipes/railway_guide.json). */
public final class ModRecipes {
	public static final RecipeSerializer<GuideBookRecipe> RAILWAY_GUIDE = Platform.INSTANCE.register(
			BuiltInRegistries.RECIPE_SERIALIZER, IronHorse.id("railway_guide"),
			new SimpleCraftingRecipeSerializer<>(GuideBookRecipe::new));

	private ModRecipes() {
	}

	public static void init() {
	}
}
