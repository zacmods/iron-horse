package com.zacmods.ironhorse.block;

/**
 * A block that keeps something outside itself (wires, a name, links, settings) and clears it away in
 * {@code affectNeighborsAfterRemoval}. Minecraft 1.21.5 doesn't call that for blocks replaced by
 * commands such as {@code /setblock} and {@code /fill} (1.21.6 does again), so
 * {@link com.zacmods.ironhorse.mixin.LevelChunkMixin} calls it for these blocks.
 */
public interface CleansUpWhenRemoved {
}
