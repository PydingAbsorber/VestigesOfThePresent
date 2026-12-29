package com.pyding.vp.client.sounds;

import com.pyding.vp.client.MysteryChestScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class MysteryChestMusic {
    private static GuiSound active;

    private MysteryChestMusic() {}

    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (active == null || active.isStopped()) {
            active = new GuiSound();
            minecraft.getSoundManager().play(active);
        }
        active.target = 0.20F;
    }

    public static void close() {
        if (active != null) active.target = 0;
    }

    private static final class GuiSound extends AbstractTickableSoundInstance {
        private float target = 0.20F;

        private GuiSound() {
            super(SoundRegistry.AMBIENT.get(), SoundSource.RECORDS, RandomSource.create());
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.looping = true;
            this.volume = 0.20F;
        }

        @Override
        public void tick() {
            if (!(Minecraft.getInstance().screen instanceof MysteryChestScreen)) target = 0;
            if (this.volume < target) this.volume = Math.min(target, this.volume + 0.0125F);
            else if (this.volume > target) this.volume = Math.max(target, this.volume - 0.0125F);
            if (target == 0 && this.volume <= 0.0001F) {
                this.stop();
                if (active == this) active = null;
            }
        }
    }
}
