package dev.cmh.finery.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A stone amulet with a green gem, worn as a charm. Its little secret: used, it whispers (an amethyst chime and a few
 * enchanting glyphs), heard and seen by the player holding it only. It changes nothing else.
 */
public class WhisperingAmuletItem extends Item {
    public WhisperingAmuletItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient) {
            world.playSound(user, user.getX(), user.getEyeY(), user.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9f,
                    0.8f + world.random.nextFloat() * 0.4f);
            for (int i = 0; i < 8; i++) {
                double angle = world.random.nextDouble() * Math.PI * 2;
                world.addParticle(ParticleTypes.ENCHANT, user.getX() + Math.cos(angle) * 0.6, user.getEyeY() + world.random.nextDouble() * 0.4,
                        user.getZ() + Math.sin(angle) * 0.6, -Math.cos(angle) * 0.4, -0.2, -Math.sin(angle) * 0.4);
            }
        }
        user.getItemCooldownManager().set(this, 40);
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("item.finery.whispering_amulet.lore").formatted(Formatting.GRAY, Formatting.ITALIC));
    }
}
