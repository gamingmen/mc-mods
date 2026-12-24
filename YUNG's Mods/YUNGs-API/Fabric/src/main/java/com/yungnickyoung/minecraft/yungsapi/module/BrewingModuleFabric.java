package com.yungnickyoung.minecraft.yungsapi.module;

import com.yungnickyoung.minecraft.yungsapi.YungsApiCommon;
import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegisterUtils;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.predicates.PotionsPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;
import java.util.function.Supplier;

/**
 * Registration of brewing recipes added with {@link AutoRegisterUtils#registerBrewingRecipe}.
 * As of Minecraft 26.3, brewing recipes are regular data-driven recipes, each covering a single container item.
 */
public class BrewingModuleFabric {
    private static final List<Item> CONTAINERS = List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);

    public static void addBrewingRecipe(Holder<Potion> inputPotion, Supplier<Item> ingredient, Holder<Potion> outputPotion) {
        DynamicRegistrySetupCallback.EVENT.register(view -> view.getOptional(Registries.RECIPE).ifPresent(registry -> {
            for (Item container : CONTAINERS) {
                register(registry, container, inputPotion, ingredient.get(), container, outputPotion);
            }

            // Vanilla only provides container conversion recipes (e.g. potion to splash potion) for its own potions
            for (Holder<Potion> potion : List.of(inputPotion, outputPotion)) {
                if (!getId(potion).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                    register(registry, Items.POTION, potion, Items.GUNPOWDER, Items.SPLASH_POTION, potion);
                    register(registry, Items.SPLASH_POTION, potion, Items.DRAGON_BREATH, Items.LINGERING_POTION, potion);
                }
            }
        }));
    }

    private static void register(Registry<Recipe<?>> registry, Item inputContainer, Holder<Potion> inputPotion, Item reagent, Item outputContainer, Holder<Potion> outputPotion) {
        Identifier id = Identifier.fromNamespaceAndPath(YungsApiCommon.MOD_ID, "brewing/%s/%s/%s".formatted(
                BuiltInRegistries.ITEM.getKey(inputContainer).toDebugFileName(),
                getId(inputPotion).toDebugFileName(),
                BuiltInRegistries.ITEM.getKey(reagent).toDebugFileName()));
        ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
        if (registry.containsKey(key)) return;

        Registry.register(registry, key, new BrewingRecipe(
                PotionIngredient.of(inputContainer, PotionsPredicate.ofPotion(inputPotion)),
                PotionIngredient.of(reagent),
                new ItemStackTemplate(outputContainer, DataComponentPatch.builder()
                        .set(DataComponents.POTION_CONTENTS, new PotionContents(outputPotion))
                        .build())));
    }

    private static Identifier getId(Holder<Potion> potion) {
        return potion.unwrapKey().orElseThrow().identifier();
    }
}
