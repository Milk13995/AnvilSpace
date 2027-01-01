package com.milk.anvilplus.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Only the uppermost rock wears a thermal rim. The lower strata keep their mineral texture. */
public final class ThermalDeepslateBlock extends Block {
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");

    private final PlanetStone material;

    ThermalDeepslateBlock(Properties properties, PlanetStone material) {
        super(properties);
        this.material = material;
        registerDefaultState(defaultBlockState().setValue(COVERED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COVERED);
    }

    public boolean matchesCap(BlockState above) {
        return material == PlanetStone.FROSTED ? above.is(Blocks.SNOW_BLOCK) || above.is(Blocks.SNOW)
                : above.is(Blocks.MAGMA_BLOCK);
    }

    private boolean covered(BlockState above) {
        return !matchesCap(above) && (!above.getFluidState().isEmpty() || above.canOcclude()
                || above.is(material.slab.get()));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var above = context.getLevel().getBlockState(context.getClickedPos().above());
        return defaultBlockState().setValue(COVERED, covered(above));
    }

    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                               LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.UP ? state.setValue(COVERED, covered(neighbor)) : state;
    }
}
