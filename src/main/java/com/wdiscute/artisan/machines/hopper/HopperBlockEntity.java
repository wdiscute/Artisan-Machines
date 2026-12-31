package com.wdiscute.artisan.machines.hopper;

import com.mojang.serialization.Codec;
import com.wdiscute.artisan.ArtisanConfig;
import com.wdiscute.artisan.machines.AbstractMachineBlock;
import com.wdiscute.artisan.machines.AbstractMachineBlockEntity;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import com.wdiscute.artisan.registry.ArtisanBlockEntities;
import com.wdiscute.artisan.registry.ArtisanDataMaps;
import com.wdiscute.utils.TickableBlockEntity;
import com.wdiscute.utils.ValueHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HopperBlockEntity extends BlockEntity implements TickableBlockEntity, MenuProvider
{
    List<AbstractModifier> modifiers = List.of();
    public UUID player;
    int index = 0;
    public int charges = 0;
    public int maxCharges = 0;

    public ItemStacksResourceHandler fuel = new ItemStacksResourceHandler(1)
    {
        @Override
        public boolean isValid(int index, ItemResource resource)
        {
            return ArtisanDataMaps.getHopperCharges(resource.toStack()) > 0;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents)
        {
            setChanged();
        }
    };

    public ItemStacksResourceHandler input = new ItemStacksResourceHandler(9)
    {
        @Override
        protected void onContentsChanged(int index, ItemStack previousContents)
        {
            setChanged();
        }
    };

    public ItemStacksResourceHandler inventory = new ItemStacksResourceHandler(9)
    {
        @Override
        protected void onContentsChanged(int index, ItemStack previousContents)
        {
            setChanged();
        }
    };

    ResourceHandler<ItemResource> inputHandler = insertOnly(input);
    ResourceHandler<ItemResource> fuelHandler = insertOnly(fuel);

    ResourceHandler<ItemResource> outputHandler = new DelegatingResourceHandler<>(inventory)
    {
        @Override
        public boolean isValid(int index, ItemResource resource)
        {
            return false;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction)
        {
            return 0;
        }

        @Override
        public int insert(ItemResource resource, int amount, TransactionContext transaction)
        {
            return 0;
        }
    };

    public HopperBlockEntity(BlockPos blockPos, BlockState blockState)
    {
        super(ArtisanBlockEntities.HOPPER.get(), blockPos, blockState);
    }

    public HopperBlockEntity(BlockEntityType<?> type, BlockPos blockPos, BlockState blockState)
    {
        super(type, blockPos, blockState);
    }

    public int getRangeX()
    {
        return ArtisanConfig.HOPPER_RANGE_X.get();
    }

    public int getRangeY()
    {
        return ArtisanConfig.HOPPER_RANGE_Y.get();
    }

    public int getRangeZ()
    {
        return ArtisanConfig.HOPPER_RANGE_Z.get();
    }

    private static ResourceHandler<ItemResource> insertOnly(ItemStacksResourceHandler handler)
    {
        return new DelegatingResourceHandler<>(handler)
        {
            @Override
            public int extract(int index, ItemResource resource, int amount, TransactionContext transaction)
            {
                return 0;
            }

            @Override
            public int extract(ItemResource resource, int amount, TransactionContext transaction)
            {
                return 0;
            }
        };
    }

    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable Direction side)
    {
        if (side == null) return null;
        if (side == Direction.UP) return inputHandler;
        if (side == Direction.DOWN) return outputHandler;
        return fuelHandler;
    }

    @Override
    public void tickServer(ServerLevel level, BlockPos pos, BlockState state)
    {
        TickableBlockEntity.super.tickServer(level, pos, state);

        int rangeX = getRangeX();
        int rangeY = getRangeY();
        int rangeZ = getRangeZ();
        int sizeX = rangeX * 2 + 1;
        int sizeZ = rangeZ * 2 + 1;

        index = (index + 1) % (sizeX * sizeZ * (rangeY * 2 + 1));

        BlockPos bp = pos.offset(index % sizeX - rangeX, index / (sizeX * sizeZ) - rangeY, index / sizeX % sizeZ - rangeZ);

        if (!hasCharge()) return;
        if (!level.isLoaded(bp)) return;

        if (!(level.getBlockEntity(bp) instanceof AbstractMachineBlockEntity adbe)) return;

        AbstractMachineBlock.State machineState = level.getBlockState(bp).getOptionalValue(AbstractMachineBlock.STATE).orElse(AbstractMachineBlock.State.WORKING);

        if (machineState.equals(AbstractMachineBlock.State.WORKING)) return;

        refreshModifiers(level);

        if (machineState.equals(AbstractMachineBlock.State.IDLE))
            insert(level, bp, adbe);

        if (machineState.equals(AbstractMachineBlock.State.HARVESTABLE))
            harvest(adbe);
    }

    private void insert(ServerLevel level, BlockPos bp, AbstractMachineBlockEntity adbe)
    {
        List<ItemStack> stacks = new ArrayList<>(input.copyToList());

        for (ItemStack stack : stacks)
        {
            if (stack.isEmpty()) continue;

            if (adbe.tryStartRecipe(stack, stacks, true))
            {
                //write the consumed stacks back
                for (int i = 0; i < stacks.size(); i++)
                    input.set(i, ItemResource.of(stacks.get(i)), stacks.get(i).getCount());

                level.playSound(null, bp, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS);
                useCharge(adbe);
                return;
            }
        }
    }

    private void harvest(AbstractMachineBlockEntity adbe)
    {
        List<ItemStack> results = adbe.getHarvestResults(modifiers);
        if (!canFit(results)) return;

        for (ItemStack stack : adbe.harvest(modifiers, results))
            if (!stack.isEmpty())
                ResourceHandlerUtil.insertStacking(inventory, ItemResource.of(stack), stack.getCount(), null);

        useCharge(adbe);
    }

    private boolean hasCharge()
    {
        return charges > 0 || ArtisanDataMaps.getHopperCharges(fuel.getResource(0).toStack()) > 0;
    }

    private void useCharge(AbstractMachineBlockEntity adbe)
    {
        if (modifiers.stream().anyMatch(o -> !o.shouldConsumeHopperFuel(this, adbe))) return;

        if (charges <= 0)
        {
            charges = ArtisanDataMaps.getHopperCharges(fuel.getResource(0).toStack());
            maxCharges = charges;
            fuel.set(0, fuel.getResource(0), fuel.getAmountAsInt(0) - 1);
        }

        charges--;
        setChanged();
    }

    private boolean canFit(List<ItemStack> results)
    {
        //simulate inserting everything, then roll back
        try (Transaction tx = Transaction.openRoot())
        {
            for (ItemStack stack : results)
                if (!stack.isEmpty() && ResourceHandlerUtil.insertStacking(inventory, ItemResource.of(stack), stack.getCount(), tx) < stack.getCount())
                    return false;

            return true;
        }
    }

    @Override
    public Component getDisplayName()
    {
        return Component.translatable("block.artisan_machines.hopper");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player)
    {
        return new HopperMenu(i, inventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer)
    {
        buffer.writeBlockPos(getBlockPos());
    }

    public void refreshModifiers(ServerLevel level)
    {
        if (player == null) return;

        Player owner = level.getPlayerByUUID(player);
        if (owner == null) return;

        modifiers = List.copyOf(AbstractModifier.getPlayerModifiers(owner));
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state)
    {
        super.preRemoveSideEffects(pos, state);

        List<ItemStack> stacks = new ArrayList<>(fuel.copyToList());
        stacks.addAll(input.copyToList());
        stacks.addAll(inventory.copyToList());

        for (ItemStack stack : stacks)
        {
            if (stack.isEmpty()) continue;

            Vec3 vec3 = Vec3.atLowerCornerWithOffset(pos, 0.5, 0.5, 0.5).offsetRandom(level.getRandom(), 0.7F);
            ItemEntity itementity = new ItemEntity(level, vec3.x(), vec3.y(), vec3.z(), stack.copy());
            itementity.setDefaultPickUpDelay();
            level.addFreshEntity(itementity);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);

        ValueHelper.store("player", UUIDUtil.CODEC, player, output);
        ValueHelper.store("modifiers", AbstractModifier.CODEC.listOf(), modifiers, output);
        ValueHelper.store("charges", Codec.INT, charges, output);
        ValueHelper.store("max_charges", Codec.INT, maxCharges, output);
        fuel.serialize(output.child("fuel"));
        input.serialize(output.child("input"));
        inventory.serialize(output.child("inventory"));
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);

        player = ValueHelper.read("player", UUIDUtil.CODEC, input).orElse(null);
        modifiers = ValueHelper.read("modifiers", AbstractModifier.CODEC.listOf(), input).orElse(List.of());
        charges = ValueHelper.read("charges", Codec.INT, input).orElse(0);
        maxCharges = ValueHelper.read("max_charges", Codec.INT, input).orElse(0);
        fuel.deserialize(input.childOrEmpty("fuel"));
        this.input.deserialize(input.childOrEmpty("input"));
        inventory.deserialize(input.childOrEmpty("inventory"));
    }
}
