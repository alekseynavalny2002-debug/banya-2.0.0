package ru.banya;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Предмет «Баня»: по ПКМ на землю строит готовый домик с печью. */
public class BanyaItem extends Item {
    public BanyaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockPos origin = context.getClickedPos().relative(context.getClickedFace());
        Direction forward = context.getHorizontalDirection();
        ItemStack stack = context.getItemInHand();

        if (!player.mayUseItemAt(origin, context.getClickedFace(), stack) || !hasRoom(level, origin, forward)) {
            player.displayClientMessage(Component.translatable("message.banya.no_room"), true);
            return InteractionResult.FAIL;
        }
        build(level, origin, forward);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    // right: вбок, up: вверх, depth: вперёд от игрока
    private static BlockPos at(BlockPos origin, Direction forward, int right, int up, int depth) {
        return origin.relative(forward, depth).relative(forward.getClockWise(), right).above(up);
    }

    private static boolean hasRoom(Level level, BlockPos origin, Direction forward) {
        if (!level.getBlockState(origin).canBeReplaced()) return false;
        for (int r = -4; r <= 4; r++) {
            for (int u = 0; u <= 4; u++) {
                for (int d = 0; d <= 7; d++) {
                    BlockPos pos = at(origin, forward, r, u, d);
                    if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) return false;
                }
            }
        }
        return true;
    }

    private static void put(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
    }

    private static void build(Level level, BlockPos origin, Direction forward) {
        BlockState spruce = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState dark = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

        // Пол и крыша.
        for (int r = -3; r <= 3; r++) {
            for (int d = 1; d <= 6; d++) {
                put(level, at(origin, forward, r, 0, d), dark);
                put(level, at(origin, forward, r, 4, d), dark);
            }
        }
        // Стены с бревенчатыми углами и ровно одним маленьким окном 1x1.
        for (int u = 1; u <= 3; u++) {
            for (int r = -3; r <= 3; r++) {
                for (int d = 1; d <= 6; d++) {
                    boolean perimeter = Math.abs(r) == 3 || d == 1 || d == 6;
                    if (!perimeter) continue;
                    boolean corner = Math.abs(r) == 3 && (d == 1 || d == 6);
                    BlockState wall = corner ? log : spruce;
                    if (r == 3 && u == 2 && d == 3) wall = Blocks.GLASS_PANE.defaultBlockState();
                    if (d == 1 && r == 0 && (u == 1 || u == 2)) wall = Blocks.AIR.defaultBlockState();
                    put(level, at(origin, forward, r, u, d), wall);
                }
            }
        }

        // Декоративные балки, наружные наличники и карниз.
        for (int r : new int[]{-3, 3}) {
            for (int d : new int[]{1, 6}) {
                put(level, at(origin, forward, r, 3, d),
                        Blocks.SPRUCE_LOG.defaultBlockState().setValue(
                                net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Y));
            }
        }
        for (int r = -3; r <= 3; r++) {
            put(level, at(origin, forward, r, 3, 1), Blocks.SPRUCE_SLAB.defaultBlockState());
            put(level, at(origin, forward, r, 3, 6), Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        for (int d = 1; d <= 6; d++) {
            put(level, at(origin, forward, -4, 4, d), Blocks.SPRUCE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, forward.getClockWise()));
            put(level, at(origin, forward, 4, 4, d), Blocks.SPRUCE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, forward.getCounterClockWise()));
        }

        // Дверь и крыльцо.
        put(level, origin, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, forward));
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, forward);
        put(level, at(origin, forward, 0, 1, 1), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, at(origin, forward, 0, 2, 1), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int r = -1; r <= 1; r++) put(level, at(origin, forward, r, 0, 0), Blocks.SPRUCE_SLAB.defaultBlockState());

        // Двухъярусные полки, фонарь и печь.
        for (int d = 3; d <= 5; d++) {
            put(level, at(origin, forward, -2, 1, d), Blocks.SPRUCE_SLAB.defaultBlockState());
            put(level, at(origin, forward, 2, 1, d), Blocks.SPRUCE_SLAB.defaultBlockState());
            put(level, at(origin, forward, -2, 2, d), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
            put(level, at(origin, forward, 2, 2, d), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        }
        put(level, at(origin, forward, 0, 3, 3),
                Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, at(origin, forward, 0, 1, 5),
                Banya.STOVE.get().defaultBlockState().setValue(StoveBlock.FACING, forward.getOpposite()));
    }

}
