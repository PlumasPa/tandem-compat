package com.tandem.compat.recipe.mekanism.neoforge.mc1_21_1;

import com.tandem.api.recipe.RecipeProvider;
import com.tandem.api.recipe.RecipeSnapshotDto;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Mekanism 10.7 recipe provider.
 *
 * <p>{@code MekanismRecipe.getIngredients()} is empty for machine recipes, so vanilla cannot see
 * their inputs. This provider reads the public {@link ItemStackIngredient} and
 * {@link ItemStackToItemStackRecipe#getOutputDefinition()} on the server thread.</p>
 */
final class MekanismRecipeProvider implements RecipeProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/recipe-mekanism");

    private final String id;
    private final String modId;
    private final String apiVersion;

    MekanismRecipeProvider(String id, String modId, String apiVersion) {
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
        return 40;
    }

    @Override
    public boolean isAvailable() {
        try {
            return ServerLifecycleHooks.getCurrentServer() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public List<RecipeSnapshotDto> collect() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return List.of();
        }
        List<RecipeSnapshotDto> result = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            try {
                if (!(holder.value() instanceof ItemStackToItemStackRecipe recipe)) {
                    continue;
                }
                RecipeSnapshotDto snapshot = normalize(server, holder, recipe);
                if (snapshot != null) {
                    result.add(snapshot);
                }
            } catch (Throwable t) {
                if (result.size() < 5) {
                    LOG.debug("Mekanism recipe skipped: {}", t.toString());
                }
            }
        }
        return result;
    }

    private static RecipeSnapshotDto normalize(MinecraftServer server, RecipeHolder<?> holder,
                                               ItemStackToItemStackRecipe recipe) {
        RecipeSnapshotDto.IngredientDto input = input(recipe.getInput());
        if (input == null) {
            return null;
        }
        List<RecipeSnapshotDto.IngredientDto> outputs = outputs(recipe);
        if (outputs.isEmpty()) {
            return null;
        }
        String type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()).toString();
        String machine = machineFor(type);
        List<String> catalysts = machine == null ? List.of() : List.of(machine);
        return new RecipeSnapshotDto(holder.id().toString(), "mekanism", type, type, machine,
                catalysts, List.of(input), outputs, null, null, null, List.of(), List.of(),
                List.of("mekanism"));
    }

    private static RecipeSnapshotDto.IngredientDto input(ItemStackIngredient ingredient) {
        if (ingredient == null) {
            return null;
        }
        SizedIngredient sized = ingredient.ingredient();
        int count = Math.max(1, sized == null ? 1 : sized.count());
        List<String> alternatives = new ArrayList<>();
        String representative = null;
        String tag = null;
        if (sized != null) {
            Ingredient vanilla = sized.ingredient();
            for (Ingredient.Value value : vanilla.getValues()) {
                if (value instanceof Ingredient.TagValue tagValue) {
                    if (tag == null) {
                        tag = "#" + tagValue.tag().location();
                    }
                    for (ItemStack stack : tagValue.getItems()) {
                        if (representative == null) {
                            representative = itemId(stack);
                        }
                        addAlternative(alternatives, itemId(stack));
                    }
                } else if (value instanceof Ingredient.ItemValue itemValue) {
                    String item = itemId(itemValue.item());
                    if (representative == null) {
                        representative = item;
                    }
                    addAlternative(alternatives, item);
                }
            }
        }
        if (representative == null) {
            for (ItemStack stack : ingredient.getRepresentations()) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                String item = itemId(stack);
                if (representative == null) {
                    representative = item;
                }
                addAlternative(alternatives, item);
            }
        }
        if (representative == null) {
            return null;
        }
        return new RecipeSnapshotDto.IngredientDto(representative, count, alternatives,
                1.0D, tag);
    }

    private static List<RecipeSnapshotDto.IngredientDto> outputs(
            ItemStackToItemStackRecipe recipe) {
        List<RecipeSnapshotDto.IngredientDto> outputs = new ArrayList<>();
        for (ItemStack stack : recipe.getOutputDefinition()) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String item = itemId(stack);
            outputs.add(new RecipeSnapshotDto.IngredientDto(item, Math.max(1, stack.getCount()),
                    List.of(item), 1.0D, null));
        }
        return outputs;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static void addAlternative(List<String> alternatives, String item) {
        if (item != null && !alternatives.contains(item) && alternatives.size() < 8) {
            alternatives.add(item);
        }
    }

    private static String machineFor(String type) {
        if (type == null) {
            return null;
        }
        String path = type.contains(":") ? type.substring(type.indexOf(':') + 1) : type;
        return switch (path) {
            case "enriching" -> "mekanism:enrichment_chamber";
            case "crushing" -> "mekanism:crusher";
            case "smelting" -> "mekanism:energized_smelter";
            case "purifying" -> "mekanism:purification_chamber";
            case "injecting" -> "mekanism:chemical_injection_chamber";
            case "compressing" -> "mekanism:osmium_compressor";
            case "combining" -> "mekanism:combiner";
            case "sawing" -> "mekanism:precision_sawmill";
            default -> null;
        };
    }
}
