package com.yungnickyoung.minecraft.yungsapi.module;

import com.yungnickyoung.minecraft.yungsapi.YungsApiCommon;
import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegisterUtils;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.DispatcherProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.NumberDispatcher;

import java.util.List;
import java.util.function.Supplier;

/**
 * Registration of compostable items added with {@link AutoRegisterUtils#addCompostableItem}.
 * As of Minecraft 26.3, compostable items are defined by an item component, which references a data-driven
 * int provider determining the number of layers to add.
 */
public class CompostModuleFabric {
    private static final int CHANCE_PRECISION = 10000;

    public static void addCompostableItem(Supplier<Item> ingredient, float compostChance) {
        int weight = Math.clamp(Math.round(compostChance * CHANCE_PRECISION), 0, CHANCE_PRECISION);
        ResourceKey<ContextIntProvider> layersKey = ResourceKey.create(Registries.CONTEXT_INT_PROVIDER,
                Identifier.fromNamespaceAndPath(YungsApiCommon.MOD_ID, "compostable/" + weight));

        DynamicRegistrySetupCallback.EVENT.register(view -> view.getOptional(Registries.CONTEXT_INT_PROVIDER).ifPresent(registry -> {
            if (!registry.containsKey(layersKey)) {
                Registry.register(registry, layersKey, createLayersProvider(weight));
            }
        }));
        DefaultItemComponentEvents.MODIFY.register(context -> context.modify(ingredient.get(),
                builder -> builder.set(DataComponents.COMPOSTABLE, new Compostable(layersKey))));
    }

    /**
     * Mirrors the vanilla providers: a layer is added with the given chance, or always if the composter is empty.
     */
    private static ContextIntProvider createLayersProvider(int weight) {
        if (weight <= 0) return ContextIntProviders.exactly(0).value();
        if (weight >= CHANCE_PRECISION) return ContextIntProviders.exactly(1).value();

        var emptyComposter = MatchBlock.blockMatches(BuiltInRegistries.BLOCK, Blocks.COMPOSTER,
                StatePropertiesPredicate.Builder.properties().hasProperty(ComposterBlock.LEVEL, 0)).build();
        return new NumberDispatcher(
                List.of(new DispatcherProvider.Case<>(Holder.direct(emptyComposter), ContextIntProviders.exactly(1))),
                ContextIntProviders.weighted(WeightedList.<Holder<ContextIntProvider>>builder()
                        .add(ContextIntProviders.exactly(1), weight)
                        .add(ContextIntProviders.exactly(0), CHANCE_PRECISION - weight)
                        .build()));
    }
}
