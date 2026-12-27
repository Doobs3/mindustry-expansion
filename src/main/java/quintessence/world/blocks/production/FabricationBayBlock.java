package quintessence.world.blocks.production;

import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Items;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.blocks.payloads.BuildPayload;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.PayloadBlock;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceTier4Blocks;
import quintessence.world.production.FabricationBayModel;
import quintessence.world.production.FabricationBayModel.BayRecipeId;
import quintessence.world.production.FabricationBayModel.BayType;

import java.util.List;

/**
 * Baia Produttiva 4x4 configurabile per macromoduli 2x2 e wafer di silicio (§4.3, Decisione 0003).
 */
public class FabricationBayBlock extends PayloadBlock {
    public BayType bayType = BayType.MECHANICAL_WORKSHOP;

    public FabricationBayBlock(String name, BayType bayType) {
        super(name);
        this.bayType = bayType;
        size = 4;
        solid = true;
        configurable = true;
        hasPower = true;
        hasItems = true;
        hasLiquids = true;
        outputsLiquid = true;
        acceptsPayload = true;
        outputsPayload = true;
        acceptsUnitPayloads = false;
        itemCapacity = 60;
        liquidCapacity = 80.0f;
        rotate = true;
        buildType = FabricationBayBuild::new;

        config(Integer.class, (FabricationBayBuild b, Integer ord) -> {
            BayRecipeId[] all = BayRecipeId.values();
            if (ord != null && ord >= 0 && ord < all.length && FabricationBayModel.isValidSelection(bayType, all[ord])) {
                b.selectedRecipe = all[ord];
                b.progress = 0.0f;
            }
        });
    }

    private static Block macromoduleBlockFor(BayRecipeId recipe) {
        switch (recipe) {
            case HEAVY_MECH_FRAME:
                return QuintessenceTier4Blocks.heavyMechFrame;
            case VECTORED_PROPULSION:
                return QuintessenceTier4Blocks.vectoredPropulsionModule;
            case AVIONICS_GUIDANCE:
                return QuintessenceTier4Blocks.avionicsGuidanceModule;
            case KINETIC_TURRET:
                return QuintessenceTier4Blocks.kineticTurretModule;
            case SATURATION_LAUNCHER:
                return QuintessenceTier4Blocks.saturationLauncherModule;
            default:
                return null;
        }
    }

    private static ItemStack[] itemsFor(BayRecipeId recipe) {
        switch (recipe) {
            case HEAVY_MECH_FRAME:
                return ItemStack.with(QuintessenceItems.hardenedSteel, 8, QuintessenceItems.carbide, 4, QuintessenceItems.titanium, 6);
            case VECTORED_PROPULSION:
                return ItemStack.with(QuintessenceItems.titanium, 6, QuintessenceItems.aluminium, 8);
            case SILICON_WAFER:
                return ItemStack.with(Items.silicon, 2);
            case AVIONICS_GUIDANCE:
                return ItemStack.with(QuintessenceItems.siliconWafer, 4, QuintessenceItems.bioplastic, 6, Items.copper, 8);
            case KINETIC_TURRET:
                return ItemStack.with(QuintessenceItems.hardenedSteel, 8, QuintessenceItems.aluminium, 6, QuintessenceItems.depletedUranium, 4, Items.graphite, 6);
            case SATURATION_LAUNCHER:
                return ItemStack.with(QuintessenceItems.aluminium, 8, QuintessenceItems.bioplastic, 6);
            default:
                return ItemStack.empty;
        }
    }

    private static Liquid liquidFor(BayRecipeId recipe) {
        switch (recipe) {
            case VECTORED_PROPULSION:
                return QuintessenceLiquids.hydrogen;
            case SILICON_WAFER:
                return QuintessenceLiquids.acid;
            case SATURATION_LAUNCHER:
                return QuintessenceLiquids.lpg;
            default:
                return null;
        }
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-bay-progress", (FabricationBayBuild entity) ->
            new Bar(
                () -> entity.selectedRecipe.outputId + " " + Math.round(entity.progress * 100f) + "%",
                () -> Pal.accent,
                () -> entity.progress
            )
        );
    }

    public class FabricationBayBuild extends PayloadBlockBuild<Payload> {
        public BayRecipeId selectedRecipe;
        public float progress = 0.0f;

        public FabricationBayBuild() {
            List<BayRecipeId> options = FabricationBayModel.recipesForBay(bayType);
            selectedRecipe = options.isEmpty() ? BayRecipeId.HEAVY_MECH_FRAME : options.get(0);
        }

        @Override
        public void buildConfiguration(Table table) {
            for (BayRecipeId option : FabricationBayModel.recipesForBay(bayType)) {
                table.button(option.outputId, () -> configure(option.ordinal())).size(210f, 36f).row();
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            if (items == null || items.get(item) >= itemCapacity) {
                return false;
            }
            for (ItemStack stack : itemsFor(selectedRecipe)) {
                if (stack.item == item) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            Liquid req = liquidFor(selectedRecipe);
            return req != null && liquid == req && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public boolean acceptPayload(Building source, Payload p) {
            return false;
        }

        private boolean hasIngredients() {
            if (items == null) {
                return false;
            }
            for (ItemStack stack : itemsFor(selectedRecipe)) {
                if (items.get(stack.item) < stack.amount) {
                    return false;
                }
            }
            Liquid req = liquidFor(selectedRecipe);
            if (req != null) {
                float min = selectedRecipe == BayRecipeId.SILICON_WAFER ? Balance.SILICON_WAFER_ACID_USAGE : Balance.BAY_T4_FLUID_USAGE;
                return liquids != null && liquids.get(req) >= min * 2.0f;
            }
            return true;
        }

        private void consumeIngredients() {
            for (ItemStack stack : itemsFor(selectedRecipe)) {
                items.remove(stack.item, stack.amount);
            }
        }

        @Override
        public void updateTile() {
            if (payload != null) {
                moveOutPayload();
            }

            if (selectedRecipe == BayRecipeId.SILICON_WAFER) {
                dump(QuintessenceItems.siliconWafer);
                dumpLiquid(QuintessenceLiquids.acidWaste);
            }

            boolean outputBlocked = selectedRecipe.outputsMacromodule
                ? payload != null
                : (items != null && items.get(QuintessenceItems.siliconWafer) >= itemCapacity);

            if (efficiency > 0.0f && !outputBlocked && hasIngredients()) {
                Liquid req = liquidFor(selectedRecipe);
                float dt = edelta();
                if (req != null && liquids != null) {
                    float rate = selectedRecipe == BayRecipeId.SILICON_WAFER ? Balance.SILICON_WAFER_ACID_USAGE : Balance.BAY_T4_FLUID_USAGE;
                    liquids.remove(req, Math.min(liquids.get(req), rate * dt));
                    if (selectedRecipe == BayRecipeId.SILICON_WAFER) {
                        float space = liquidCapacity - liquids.get(QuintessenceLiquids.acidWaste);
                        if (space > 0.0f) {
                            handleLiquid(this, QuintessenceLiquids.acidWaste, Math.min(space, Balance.SILICON_WAFER_WASTE_OUTPUT * dt));
                        }
                    }
                }
                float craftTime = selectedRecipe == BayRecipeId.SILICON_WAFER
                    ? Balance.SILICON_WAFER_CRAFT_TIME
                    : Balance.BAY_T4_CRAFT_TIME;
                progress += dt / craftTime;
                if (progress >= 1.0f) {
                    progress = 0.0f;
                    consumeIngredients();
                    if (selectedRecipe.outputsMacromodule) {
                        Block moduleBlock = macromoduleBlockFor(selectedRecipe);
                        if (moduleBlock != null) {
                            payload = new BuildPayload(moduleBlock, team);
                        }
                    } else if (items != null) {
                        items.add(QuintessenceItems.siliconWafer, 1);
                    }
                }
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.b(selectedRecipe.ordinal());
            write.f(progress);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            int ord = read.b();
            BayRecipeId[] all = BayRecipeId.values();
            if (ord >= 0 && ord < all.length && FabricationBayModel.isValidSelection(bayType, all[ord])) {
                selectedRecipe = all[ord];
            }
            progress = read.f();
        }
    }
}
