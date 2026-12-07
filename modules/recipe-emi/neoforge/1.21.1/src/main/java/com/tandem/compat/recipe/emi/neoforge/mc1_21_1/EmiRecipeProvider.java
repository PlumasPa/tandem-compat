package com.tandem.compat.recipe.emi.neoforge.mc1_21_1;

import com.tandem.api.recipe.RecipeProvider;
import com.tandem.api.recipe.RecipeSnapshotDto;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/** EMI 1.1 recipe provider using only public EMI API. */
final class EmiRecipeProvider implements RecipeProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/recipe-emi");
    private static final int MAX = 20_000;

    private final String id;
    private final String modId;
    private final String apiVersion;

    EmiRecipeProvider(String id, String modId, String apiVersion) {
        this.id = id;
        this.modId = modId;
        this.apiVersion = apiVersion;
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
        return 60;
    }

    @Override
    public boolean isAvailable() {
        try {
            return EmiApi.getRecipeManager() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public List<RecipeSnapshotDto> collect() {
        List<RecipeSnapshotDto> result = ClientThreads.onClient(this::collectOnClient, List.of());
        return result == null ? List.of() : result;
    }

    private List<RecipeSnapshotDto> collectOnClient() {
        List<RecipeSnapshotDto> result = new ArrayList<>();
        EmiRecipeManager manager = EmiApi.getRecipeManager();
        if (manager == null) {
            return result;
        }
        List<EmiRecipe> recipes = manager.getRecipes();
        if (recipes == null) {
            return result;
        }
        for (EmiRecipe recipe : recipes) {
            if (result.size() >= MAX) {
                break;
            }
            try {
                RecipeSnapshotDto snapshot = normalize(recipe);
                if (snapshot != null) {
                    result.add(snapshot);
                }
            } catch (Throwable t) {
                if (result.size() < 5) {
                    LOG.debug("EMI recipe skipped: {}", t.toString());
                }
            }
        }
        return result;
    }

    private static RecipeSnapshotDto normalize(EmiRecipe recipe) {
        String categoryId = recipe.getCategory() == null ? "unknown"
                : recipe.getCategory().getId().toString();
        List<RecipeSnapshotDto.IngredientDto> inputs = ingredients(recipe.getInputs());
        List<RecipeSnapshotDto.IngredientDto> outputs = stacks(recipe.getOutputs());
        if (outputs.isEmpty()) {
            return null;
        }
        String machine = machineFor(categoryId);
        List<String> catalysts = machine == null ? List.of() : List.of(machine);
        return new RecipeSnapshotDto(recipeId(recipe, categoryId, outputs), "emi", categoryId,
                categoryId, machine, catalysts, inputs, outputs, null, null, null,
                List.of(), List.of(), List.of("emi"));
    }

    private static List<RecipeSnapshotDto.IngredientDto> ingredients(
            List<EmiIngredient> ingredients) {
        List<RecipeSnapshotDto.IngredientDto> result = new ArrayList<>();
        if (ingredients == null) {
            return result;
        }
        for (EmiIngredient ingredient : ingredients) {
            try {
                List<EmiStack> stacks = ingredient.getEmiStacks();
                if (stacks == null || stacks.isEmpty()) {
                    continue;
                }
                List<String> alternatives = new ArrayList<>();
                String representative = null;
                for (EmiStack stack : stacks) {
                    if (stack == null || stack.isEmpty()) {
                        continue;
                    }
                    String item = stack.getId().toString();
                    if (representative == null) {
                        representative = item;
                    }
                    if (!alternatives.contains(item) && alternatives.size() < 8) {
                        alternatives.add(item);
                    }
                }
                if (representative == null) {
                    continue;
                }
                int count = (int) Math.max(1L, Math.min(Integer.MAX_VALUE,
                        ingredient.getAmount()));
                result.add(new RecipeSnapshotDto.IngredientDto(representative, count,
                        alternatives, ingredient.getChance(), null));
            } catch (Throwable ignored) {
                // Non-item ingredient (fluid/custom): the SPI currently normalizes items only.
            }
        }
        return result;
    }

    private static List<RecipeSnapshotDto.IngredientDto> stacks(List<EmiStack> stacks) {
        List<RecipeSnapshotDto.IngredientDto> result = new ArrayList<>();
        if (stacks == null) {
            return result;
        }
        for (EmiStack stack : stacks) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            try {
                String item = stack.getId().toString();
                int count = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, stack.getAmount()));
                result.add(new RecipeSnapshotDto.IngredientDto(item, count, List.of(item),
                        stack.getChance(), null));
            } catch (Throwable ignored) {
                // Ignore non-item stacks.
            }
        }
        return result;
    }

    private static String recipeId(EmiRecipe recipe, String categoryId,
                                   List<RecipeSnapshotDto.IngredientDto> outputs) {
        try {
            RecipeHolder<?> backing = recipe.getBackingRecipe();
            if (backing != null) {
                return backing.id().toString();
            }
        } catch (Throwable ignored) {
            // Fall through to the EMI id.
        }
        ResourceLocation id = recipe.getId();
        if (id != null) {
            return id.toString();
        }
        StringBuilder builder = new StringBuilder(categoryId).append("#");
        for (RecipeSnapshotDto.IngredientDto output : outputs) {
            builder.append(output.item()).append('x').append(output.count()).append('_');
        }
        return builder.toString();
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
