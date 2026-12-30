package com.omegaflowey.boss.block;

import com.omegaflowey.boss.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FloweyPotBlockEntity extends BlockEntity {
    private static final String[] QUOTES = {
            "§e* フラウィー「……何を見てるんだ？ 水くらいちょうだいよ。」",
            "§e* フラウィー「君が僕を見逃したから、仕方なくここにいるだけさ。」",
            "§e* フラウィー「この鉢、意外と居心地いいんだよね……なんでもない！」",
            "§e* フラウィー「……また、君と話すのも悪くないかもね。」"
    };
    private int quoteIndex = 0;

    public FloweyPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FLOWEY_POT_BE.get(), pos, state);
    }

    public String nextQuote() {
        String q = QUOTES[quoteIndex % QUOTES.length];
        quoteIndex++;
        setChanged();
        return q;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("QuoteIdx", quoteIndex);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        quoteIndex = tag.getInt("QuoteIdx");
    }
}
