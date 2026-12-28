package com.claudehorror.director;

import com.claudehorror.HorrorMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;

/** The abandoned cabin with the first note. */
public class House {
    public static Optional<BlockPos> tryBuild(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        int x = (int) (player.getX() + Math.cos(angle) * 80);
        int z = (int) (player.getZ() + Math.sin(angle) * 80);
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos base = new BlockPos(x, y - 1, z);
        if (!isFree(level, base)) return Optional.empty();
        build(level, base);
        return Optional.of(base);
    }

    /** Only builds on natural ground with nothing above it, so player builds stay safe. */
    private static boolean isFree(ServerLevel level, BlockPos base) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 3; dz++) {
                BlockPos g = base.offset(dx, 0, dz);
                BlockState ground = level.getBlockState(g);
                if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND)
                        || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.SNOW_BLOCK))) return false;
                for (int dy = 1; dy <= 5; dy++) {
                    BlockState s = level.getBlockState(g.above(dy));
                    if (!s.isAir() && !s.canBeReplaced()) return false;
                }
            }
        }
        return true;
    }

    public static void build(ServerLevel level, BlockPos base) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                set(level, base.offset(dx, 0, dz), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                for (int dy = 1; dy <= 3; dy++) {
                    BlockState s = corner ? Blocks.DARK_OAK_LOG.defaultBlockState()
                            : wall ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    set(level, base.offset(dx, dy, dz), s);
                }
                set(level, base.offset(dx, 4, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int dx : new int[]{-3, 3}) set(level, base.offset(dx, 2, 0), Blocks.IRON_BARS.defaultBlockState());
        BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        level.setBlock(base.offset(0, 1, -3), door, 2);
        level.setBlock(base.offset(0, 2, -3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        set(level, base.offset(-2, 3, -2), Blocks.COBWEB.defaultBlockState());
        set(level, base.offset(2, 3, 2), Blocks.COBWEB.defaultBlockState());
        set(level, base.offset(2, 1, -2), Blocks.COBWEB.defaultBlockState());
        set(level, base.offset(0, 3, 0), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockPos chest = base.offset(0, 1, 2);
        set(level, chest, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chest) instanceof ChestBlockEntity c) {
            c.setItem(4, new ItemStack(HorrorMod.NOTES.get(0).get()));
            c.setItem(12, new ItemStack(HorrorMod.FLASHLIGHT.get()));
            c.setItem(14, new ItemStack(HorrorMod.BATTERY.get(), 4));
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
    }
}
