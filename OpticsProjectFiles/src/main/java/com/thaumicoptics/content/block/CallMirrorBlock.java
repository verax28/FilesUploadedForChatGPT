package com.thaumicoptics.content.block;

import com.mojang.serialization.MapCodec;

/**
 * The call mirror: a revelation display upgraded into a member of the silver call network. It shares
 * every display behaviour and adds ringing, answering and shared calls.
 */
public class CallMirrorBlock extends RevelationDisplayBlock {
    public static final MapCodec<CallMirrorBlock> CODEC = simpleCodec(CallMirrorBlock::new);

    public CallMirrorBlock(Properties properties) {
        super(properties, true);
    }

    @Override
    protected MapCodec<? extends AbstractMirrorPaneBlock> codec() {
        return CODEC;
    }
}
