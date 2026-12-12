package com.cobbleserverutils.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

/** One inventory item, twelve occupied cells, one animated block entity and one drop. */
public final class MachineBlock extends Block implements EntityBlock {
    public static final MapCodec<MachineBlock> CODEC = simpleCodec(MachineBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 11);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH));
    }
    @Override public MapCodec<MachineBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }
    public static BlockPos anchor(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        return pos.offset(-MachineFootprint.x(part), -MachineFootprint.y(part), -MachineFootprint.z(part));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        if(!MachineCopies.mayPlace(context.getItemInHand(),context.getPlayer()))return null;
        Level level = context.getLevel();
        BlockPos anchor = context.getClickedPos();
        // Test every occupied cell before the item is consumed or any blocks are written.
        for (int i = 0; i < MachineFootprint.PARTS; i++) {
            BlockPos pos = anchor.offset(MachineFootprint.x(i), MachineFootprint.y(i), MachineFootprint.z(i));
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.hasChunkAt(pos) || !level.getBlockState(pos).canBeReplaced()
                || (context.getPlayer() != null && !level.mayInteract(context.getPlayer(), pos))) return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            if(placer instanceof Player player && level.getBlockEntity(pos) instanceof MachineEntity machine){if(MachineCopies.present(stack))machine.ledger=MachineCopies.restore(stack,player);else machine.ledger.owner=player.getUUID();machine.changed();}
            for (int i = 1; i < MachineFootprint.PARTS; i++) {
                level.setBlock(pos.offset(MachineFootprint.x(i), MachineFootprint.y(i), MachineFootprint.z(i)), state.setValue(PART, i), 3);
            }
        }
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new MachineEntity(pos, state) : null;
    }
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide || type!=MachineEntity.TYPE?null:(world,pos,current,entity)->((MachineEntity)entity).tickStock();
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && level.getBlockEntity(anchor(pos,state)) instanceof MachineEntity machine) {
            boolean rear=hit.getDirection()==state.getValue(FACING).getOpposite() && hit.getLocation().y-machine.getBlockPos().getY()<1.15;
            try {
                if(rear)MachineService.open(serverPlayer,machine,true);
                else if(player.isShiftKeyDown())MachineService.open(serverPlayer,machine,false);
                else if(machine.ledger.mode==MachineLedger.Mode.UNCONFIGURED)player.displayClientMessage(net.minecraft.network.chat.Component.literal("Set up this machine at its lower rear service vent."),true);
                else MachineService.play(serverPlayer,machine);
            }catch(Exception ex){player.displayClientMessage(net.minecraft.network.chat.Component.literal(ex.getMessage()==null?"Machine could not be used":ex.getMessage()),true);}
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int value) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity != null && entity.triggerEvent(event, value);
    }
    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) != 0) {
            BlockPos origin = anchor(pos, state);
            if (level.getBlockState(origin).is(this)) level.destroyBlock(origin, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if(!replacement.is(this)&&!level.isClientSide&&state.getValue(PART)==0&&level.getBlockEntity(pos) instanceof MachineEntity m)try{MachineAdmin.remove(m);}catch(Exception ex){System.getLogger("CobbleGacha/Machines").log(System.Logger.Level.WARNING,"Could not remove machine directory entry",ex);}
        super.onRemove(state, level, pos, replacement, moving);
        if (replacement.is(this) || level.isClientSide) return;
        BlockPos origin = anchor(pos, state);
        if (state.getValue(PART) != 0) {
            BlockState base = level.getBlockState(origin);
            if (base.is(this) && base.getValue(PART) == 0) level.destroyBlock(origin, true);
            return;
        }
        // Anchor is already gone. Removing the remaining parts cannot recurse or drop duplicates.
        for (int i = 1; i < MachineFootprint.PARTS; i++) {
            BlockPos partPos = origin.offset(MachineFootprint.x(i), MachineFootprint.y(i), MachineFootprint.z(i));
            BlockState partState = level.getBlockState(partPos);
            if (partState.is(this) && partState.getValue(PART) == i) level.removeBlock(partPos, false);
        }
    }
    public static Properties machineProperties() {
        return Properties.of().strength(3.5f, 3600000).sound(SoundType.METAL).noOcclusion()
            .lightLevel(state -> MachineFootprint.y(state.getValue(PART)) == 1 ? 9 : 0)
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }
}
