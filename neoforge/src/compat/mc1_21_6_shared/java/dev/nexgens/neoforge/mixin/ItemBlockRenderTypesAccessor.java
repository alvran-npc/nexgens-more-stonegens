package dev.nexgens.neoforge.mixin;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** Exposes the 1.21.6+ block-to-chunk-layer map for client initialization. */
@Mixin(value = ItemBlockRenderTypes.class, remap = false)
public interface ItemBlockRenderTypesAccessor {
    @Accessor(value = "TYPE_BY_BLOCK", remap = false)
    static Map<Block, ChunkSectionLayer> nexgens$getTypeByBlock() {
        throw new AssertionError("Mixin accessor should be transformed at runtime");
    }
}
