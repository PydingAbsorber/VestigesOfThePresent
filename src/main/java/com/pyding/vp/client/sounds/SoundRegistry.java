package com.pyding.vp.client.sounds;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public class SoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS, VestigesOfThePresent.MODID);

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }

    public static final RegistryObject<SoundEvent> BALL_STRIKE = registerSoundEvent("ball_strike");
    public static final RegistryObject<SoundEvent> BALL_CRACKLE = registerSoundEvent("ball_crackle");
    public static final RegistryObject<SoundEvent> CAT_SLASH = registerSoundEvent("cat_slash");
    public static final RegistryObject<SoundEvent> CAT_BLOODLOSS = registerSoundEvent("cat_bloodloss");
    public static final RegistryObject<SoundEvent> CAT_GALLOP = registerSoundEvent("cat_gallop");
    public static final RegistryObject<SoundEvent> WIND1 = registerSoundEvent("wind1");
    public static final RegistryObject<SoundEvent> WIND2 = registerSoundEvent("wind2");
    public static final RegistryObject<SoundEvent> BLACK_HOLE = registerSoundEvent("black_hole");
    public static final RegistryObject<SoundEvent> HORN1 = registerSoundEvent("horn1");
    public static final RegistryObject<SoundEvent> HORN2 = registerSoundEvent("horn2");
    public static final RegistryObject<SoundEvent> SHIELD = registerSoundEvent("shield");
    public static final RegistryObject<SoundEvent> SHIELD_BREAK = registerSoundEvent("shield_break");
    public static final RegistryObject<SoundEvent> DEATH1 = registerSoundEvent("death1");
    public static final RegistryObject<SoundEvent> DEATH2 = registerSoundEvent("death2");
    public static final RegistryObject<SoundEvent> CHAOS_CORE = registerSoundEvent("chaos_core");
    public static final RegistryObject<SoundEvent> CROWN = registerSoundEvent("crown");
    public static final RegistryObject<SoundEvent> CROWN_ULT = registerSoundEvent("crown_ult");
    public static final RegistryObject<SoundEvent> DEVOURER_BIND = registerSoundEvent("devourer_bind");
    public static final RegistryObject<SoundEvent> EXPLODE1 = registerSoundEvent("explode1");
    public static final RegistryObject<SoundEvent> EXPLODE2 = registerSoundEvent("explode2");
    public static final RegistryObject<SoundEvent> RAGE = registerSoundEvent("rage");
    public static final RegistryObject<SoundEvent> SUCCESS = registerSoundEvent("success");
    public static final RegistryObject<SoundEvent> IMPACT = registerSoundEvent("impact");
    public static final RegistryObject<SoundEvent> STOLAS1 = registerSoundEvent("stolas1");
    public static final RegistryObject<SoundEvent> HEAL1 = registerSoundEvent("heal1");
    public static final RegistryObject<SoundEvent> HEAL2 = registerSoundEvent("heal2");
    public static final RegistryObject<SoundEvent> HEAL3 = registerSoundEvent("heal3");
    public static final RegistryObject<SoundEvent> MAGIC_EFFECT1 = registerSoundEvent("magic_effect1");
    public static final RegistryObject<SoundEvent> MAGIC_EFFECT2 = registerSoundEvent("magic_effect2");
    public static final RegistryObject<SoundEvent> MAGIC1 = registerSoundEvent("magic1");
    public static final RegistryObject<SoundEvent> MAGIC2 = registerSoundEvent("magic2");
    public static final RegistryObject<SoundEvent> MAGIC3 = registerSoundEvent("magic3");
    public static final RegistryObject<SoundEvent> SOUL = registerSoundEvent("soul");
    public static final RegistryObject<SoundEvent> SOUL2 = registerSoundEvent("soul2");
    public static final RegistryObject<SoundEvent> SOUL3 = registerSoundEvent("soul3");
    public static final RegistryObject<SoundEvent> WIND3 = registerSoundEvent("wind3");
    public static final RegistryObject<SoundEvent> OVERSHIELD = registerSoundEvent("overshield");
    public static final RegistryObject<SoundEvent> OVERSHIELD_BREAK = registerSoundEvent("overshield_break");
    public static final RegistryObject<SoundEvent> BOLT = registerSoundEvent("bolt");
    public static final RegistryObject<SoundEvent> CATALYST1 = registerSoundEvent("catalyst1");
    public static final RegistryObject<SoundEvent> CATALYST2 = registerSoundEvent("catalyst2");
    public static final RegistryObject<SoundEvent> MAGIC4 = registerSoundEvent("magic4");
    public static final RegistryObject<SoundEvent> MAGIC5 = registerSoundEvent("magic5");
    public static final RegistryObject<SoundEvent> TELEPORT1 = registerSoundEvent("teleport1");
    public static final RegistryObject<SoundEvent> TELEPORT2 = registerSoundEvent("teleport2");
    public static final RegistryObject<SoundEvent> TRIGON2 = registerSoundEvent("trigon2");
    public static final RegistryObject<SoundEvent> FLESH = registerSoundEvent("flesh");
    public static final RegistryObject<SoundEvent> FLESH2 = registerSoundEvent("flesh2");
    public static final RegistryObject<SoundEvent> GRAVITY = registerSoundEvent("gravity");
    public static final RegistryObject<SoundEvent> OPEN = registerSoundEvent("open");
    public static final RegistryObject<SoundEvent> RUNE1 = registerSoundEvent("rune1");
    public static final RegistryObject<SoundEvent> RUNE2 = registerSoundEvent("rune2");
    public static final RegistryObject<SoundEvent> LYREULT = registerSoundEvent("lyreult");
    public static final RegistryObject<SoundEvent> BUBBLEPOP = registerSoundEvent("bubblepop");
    public static final RegistryObject<SoundEvent> BUBBLE1 = registerSoundEvent("bubble1");
    public static final RegistryObject<SoundEvent> BUBBLE2 = registerSoundEvent("bubble2");
    public static final RegistryObject<SoundEvent> BUBBLE3 = registerSoundEvent("bubble3");
    public static final RegistryObject<SoundEvent> BUBBLE4 = registerSoundEvent("bubble4");
    public static final RegistryObject<SoundEvent> BUBBLE5 = registerSoundEvent("bubble5");
    public static final RegistryObject<SoundEvent> LYRESONG1 = registerSoundEvent("lyresong1");
    public static final RegistryObject<SoundEvent> LYRESONG2 = registerSoundEvent("lyresong2");
    public static final RegistryObject<SoundEvent> LYRESONG3 = registerSoundEvent("lyresong3");
    public static final RegistryObject<SoundEvent> LYRESONG4 = registerSoundEvent("lyresong4");
    public static final RegistryObject<SoundEvent> LYRESONG5 = registerSoundEvent("lyresong5");
    public static final RegistryObject<SoundEvent> LYRE1 = registerSoundEvent("lyre1");
    public static final RegistryObject<SoundEvent> LYRE2 = registerSoundEvent("lyre2");
    public static final RegistryObject<SoundEvent> LYRE3 = registerSoundEvent("lyre3");
    public static final RegistryObject<SoundEvent> LYRE4 = registerSoundEvent("lyre4");
    public static final RegistryObject<SoundEvent> LYRE5 = registerSoundEvent("lyre5");
    public static final RegistryObject<SoundEvent> LYRE6 = registerSoundEvent("lyre6");
    public static final RegistryObject<SoundEvent> LYRE7 = registerSoundEvent("lyre7");
    public static final RegistryObject<SoundEvent> LYRE8 = registerSoundEvent("lyre8");
    public static final RegistryObject<SoundEvent> DESPAWN = registerSoundEvent("despawn");
    public static final RegistryObject<SoundEvent> DROP_CORRUPT1 = registerSoundEvent("drop_corrupt1");
    public static final RegistryObject<SoundEvent> DROP_CORRUPT2 = registerSoundEvent("drop_corrupt2");
    public static final RegistryObject<SoundEvent> DROP_CHAOS = registerSoundEvent("drop_chaos");
    public static final RegistryObject<SoundEvent> DROP_MIRROR = registerSoundEvent("drop_mirror");
    public static final RegistryObject<SoundEvent> CHEST_FALL = registerSoundEvent("chest_fall");
    public static final RegistryObject<SoundEvent> CHEST_COMMON = registerSoundEvent("chest_common");
    public static final RegistryObject<SoundEvent> CHEST_RARE = registerSoundEvent("chest_rare");
    public static final RegistryObject<SoundEvent> CHEST_MYTHIC = registerSoundEvent("chest_mythic");
    public static final RegistryObject<SoundEvent> CHEST_LEGENDARY = registerSoundEvent("chest_legendary");
    public static final RegistryObject<SoundEvent> AMBIENT = registerSoundEvent("ambient");
    public static final RegistryObject<SoundEvent> ARROW_READY_1 = registerSoundEvent("arrow_ready_1");
    public static final RegistryObject<SoundEvent> ARROW_READY_2 = registerSoundEvent("arrow_ready_2");
    public static final RegistryObject<SoundEvent> MAGIC_ARROW_1 = registerSoundEvent("magic_arrow_1");
    public static final RegistryObject<SoundEvent> MAGIC_ARROW_2 = registerSoundEvent("magic_arrow_2");
    public static final RegistryObject<SoundEvent> BOOK_OPEN = registerSoundEvent("book_open");
    public static final RegistryObject<SoundEvent> BOOK_CLOSE = registerSoundEvent("book_close");
    public static final RegistryObject<SoundEvent> BOOK_PAGE1 = registerSoundEvent("book_page1");
    public static final RegistryObject<SoundEvent> VESTIGE_GUI_OPEN_1 = registerSoundEvent("vestige_gui_open_1");
    public static final RegistryObject<SoundEvent> VESTIGE_GUI_OPEN_2 = registerSoundEvent("vestige_gui_open_2");
    public static final RegistryObject<SoundEvent> VESTIGE_GUI_BUTTON = registerSoundEvent("vestige_gui_button");

    private static RegistryObject<SoundEvent> registerSoundEvent(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(VestigesOfThePresent.MODID, name)));
    }
}