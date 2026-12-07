package com.tandem.compat.recipe.jei.neoforge.mc1_21_1;

import com.tandem.api.recipe.RecipeProvider;
import com.tandem.api.recipe.RecipeSnapshotDto;
import mezz.jei.api.ingredients.IIngredientSupplier;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI 19 recipe provider. Runtime is supplied by {@link JeiPluginBridge} through JEI's public
 * {@code IModPlugin.onRuntimeAvailable}; no internal JEI class is referenced.
 */
final class JeiRecipeProvider implements RecipeProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/recipe-jei");
    private static final int MAX = 20_000;
    private static volatile IJeiRuntime runtime;

    private final String id;
    private final String modId;
    private final String apiVersion;

    JeiRecipeProvider(String id, String modId, String apiVersion) {
        this.id = id;
        this.modId = modId;
        this.apiVersion = apiVersion;
    }

    static void setRuntime(IJeiRuntime value) {
        runtime = value;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String modId() {
        return modId;
    }

    @Override
    public String version() {
        return "0.1.0";
    }

    @Override
    public String apiVersion() {
        return apiVersion;
    }

    @Override
    public int priority() {
        return 50;
    }

    @Override
    public boolean isAvailable() {
        return runtime != null;
    }

    @Override
    public List<RecipeSnapshotDto> collect() {
        if (runtime == null) {
            return List.of();
        }
        List<RecipeSnapshotDto> result = ClientThreads.onClient(this::collectOnClient, List.of());
        return result == null ? List.of() : result;
    }

    private List<RecipeSnapshotDto> collectOnClient() {
        List<RecipeSnapshotDto> result = new ArrayList<>();
        IJeiRuntime current = runtime;
        if (current == null) {
            return result;
        }
        IRecipeManager manager = current.getRecipeManager();
        if (manager == null) {
            return result;
        }
        List<IRecipeCategory<?>> categories = manager.createRecipeCategoryLookup().get().toList();
        for (IRecipeCategory<?> category : categories) {
            if (result.size() >= MAX) {
                break;
            }
            try {
                collectCategory(manager, category, result);
            } catch (Throwable t) {
                LOG.debug("JEI category {} failed: {}", safeCategoryId(category), t.toString());
            }
        }
        return result;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void collectCategory(IRecipeManager manager, IRecipeCategory<?> category,
                                 List<RecipeSnapshotDto> result) {
        RecipeType<?> type = category.getRecipeType();
        if (type == null) {
            return;
        }
        List<?> recipes = manager.createRecipeLookup((RecipeType) type).get().toList();
        String typeId = type.getUid().toString();
        String machine = machineFor(typeId);
        for (Object recipe : recipes) {
            if (result.size() >= MAX) {
                return;
            }
            try {
                IIngredientSupplier supplier = manager.getRecipeIngredients(
                        (IRecipeCategory) category, recipe);
                if (supplier == null) {
                    continue;
                }
                List<RecipeSnapshotDto.IngredientDto> inputs = ingredients(
                        supplier.getIngredients(RecipeIngredientRole.INPUT));
                List<RecipeSnapshotDto.IngredientDto> outputs = ingredients(
                        supplier.getIngredients(RecipeIngredientRole.OUTPUT));
                if (outputs.isEmpty()) {
                    continue;
                }
                List<String> catalysts = machine == null ? List.of() : List.of(machine);
                List<String> notes = List.of("jei");
                result.add(new RecipeSnapshotDto(recipeId(category, type, recipe, outputs),
                        "jei", typeId, typeId, machine, catalysts, inputs, outputs,
                        null, null, null, List.of(), List.of(), notes));
            } catch (Throwable t) {
                if (result.size() < 5) {
                    LOG.debug("JEI recipe skipped in {}: {}", typeId, t.toString());
                }
            }
        }
    }

    private static List<RecipeSnapshotDto.IngredientDto> ingredients(
            List<ITypedIngredient<?>> typed) {
        List<RecipeSnapshotDto.IngredientDto> result = new ArrayList<>();
        for (ITypedIngredient<?> ingredient : typed) {
            try {
                ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
                if (stack.isEmpty()) {
                    continue;
                }
                String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                result.add(new RecipeSnapshotDto.IngredientDto(item,
                        Math.max(1, stack.getCount()), List.of(item), 1.0D, null));
            } catch (Throwable ignored) {
                // Fluid or custom ingredient type: the SPI currently normalizes item ingredients.
            }
        }
        return result;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static String recipeId(IRecipeCategory<?> category, RecipeType<?> type, Object recipe,
                                   List<RecipeSnapshotDto.IngredientDto> outputs) {
        if (recipe instanceof RecipeHolder<?> holder) {
            return holder.id().toString();
        }
        try {
            ResourceLocation registryName = ((IRecipeCategory) category).getRegistryName(recipe);
            if (registryName != null) {
                return registryName.toString();
            }
        } catch (Throwable ignored) {
            // Fall through to a generated id.
        }
        StringBuilder builder = new StringBuilder(type.getUid().toString()).append("#");
        for (RecipeSnapshotDto.IngredientDto output : outputs) {
            builder.append(output.item()).append('x').append(output.count()).append('_');
        }
        return builder.toString();
    }

    private static String safeCategoryId(IRecipeCategory<?> category) {
        try {
            return category.getRecipeType().getUid().toString();
        } catch (Throwable t) {
            return category.getClass().getName();
        }
    }

    private static String machineFor(String typeId) {
        String path = typeId == null ? "" : typeId.contains(":")
                ? typeId.substring(typeId.indexOf(':') + 1) : typeId;
        return switch (path) {
            case "smelting" -> "minecraft:furnace";
            case "blasting" -> "minecraft:blast_furnace";
            case "smoking" -> "minecraft:smoker";
            case "campfire_cooking" -> "minecraft:campfire";
            case "stonecutting" -> "minecraft:stonecutter";
            case "crafting", "crafting_shaped", "crafting_shapeless" ->
                    "minecraft:crafting_table";
            case "smithing", "smithing_transform", "smithing_trim" -> "minecraft:smithing_table";
            default -> null;
        };
    }
}
