package com.starhaven.infra;

import com.starhaven.advancement.Milestones;
import com.starhaven.item.HintItem;
import com.starhaven.registry.ModAttachments;
import com.starhaven.survival.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Gene-Therapy Kit (Stage 6I, unlocked by the Bio-Genome Archive): a medical injector made from the archive's living
 * compounds. Heals 8 hearts, Regeneration II for 20 s and Resistance for 60 s, clears every harmful effect, and repairs
 * radiation damage (the accumulated orbital dose falls to zero). Single use.
 */
public class GeneTherapyKit extends HintItem {

    public static final float HEAL = 16f;

    public GeneTherapyKit(Properties p) {
        super("gene_therapy_kit", p);
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 24; }
    @Override public SoundEvent getDrinkingSound() { return SoundEvents.BOTTLE_EMPTY; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    /** Applies the treatment (server side). */
    public static void treat(LivingEntity user) {
        user.heal(HEAL);
        List<Holder<MobEffect>> harmful = new ArrayList<>();
        for (MobEffectInstance e : user.getActiveEffects()) if (!e.getEffect().value().isBeneficial()) harmful.add(e.getEffect());
        harmful.forEach(user::removeEffect);
        user.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
        user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 0));
        if (user instanceof ServerPlayer sp) {
            PlayerData data = sp.getAttachedOrCreate(ModAttachments.PLAYER);
            if (data.radiation() > 0) sp.setAttached(ModAttachments.PLAYER, data.withRadiation(0));
            sp.displayClientMessage(Component.translatable("infra.starhaven.gene_therapy_used").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            Milestones.award(sp, "gene_therapy");
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide) treat(user);
        if (!(user instanceof Player p && p.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }
}
