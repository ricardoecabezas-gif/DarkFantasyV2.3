package com.darkrealm.client;

import com.darkrealm.entity.Caster;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/** Modelo de jugador para NPCs: poses de arco, brazos de zombi y brazos alzados al lanzar hechizos. */
public class NpcModel<T extends Mob> extends PlayerModel<T> {
    private final boolean zombieArms;

    public NpcModel(ModelPart root, boolean slim, boolean zombieArms) {
        super(root, slim);
        this.zombieArms = zombieArms;
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        HumanoidModel.ArmPose main = HumanoidModel.ArmPose.EMPTY;
        ItemStack held = entity.getMainHandItem();
        if (!held.isEmpty()) {
            main = HumanoidModel.ArmPose.ITEM;
            if (held.getItem() instanceof BowItem && entity.isAggressive()) main = HumanoidModel.ArmPose.BOW_AND_ARROW;
            else if (held.getItem() instanceof CrossbowItem && entity.isAggressive()) main = HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        HumanoidModel.ArmPose off = entity.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        if (entity.getMainArm() == HumanoidArm.RIGHT) {
            this.rightArmPose = main;
            this.leftArmPose = off;
        } else {
            this.leftArmPose = main;
            this.rightArmPose = off;
        }
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean changed = false;
        if (entity instanceof Caster c && c.isCasting()) {
            float swing = Mth.cos(ageInTicks * 0.6662F) * 0.25F;
            this.rightArm.z = 0.0F;
            this.rightArm.x = -5.0F;
            this.leftArm.z = 0.0F;
            this.leftArm.x = 5.0F;
            this.rightArm.xRot = swing;
            this.leftArm.xRot = swing;
            this.rightArm.zRot = 2.3561945F;
            this.leftArm.zRot = -2.3561945F;
            this.rightArm.yRot = 0.0F;
            this.leftArm.yRot = 0.0F;
            changed = true;
        } else if (this.zombieArms) {
            AnimationUtils.animateZombieArms(this.leftArm, this.rightArm, entity.isAggressive(), this.attackTime, ageInTicks);
            changed = true;
        }
        if (changed) {
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightSleeve.copyFrom(this.rightArm);
        }
    }
}
