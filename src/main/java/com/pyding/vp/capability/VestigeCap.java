package com.pyding.vp.capability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ItemAnimationPacket;
import com.pyding.vp.network.packets.LorePacket;
import com.pyding.vp.network.packets.SendPlayerCapaToClient;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.LeaderboardUtil;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.TameChallenge;
import com.pyding.vp.util.VanillaChallenges;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Random;
import java.util.regex.Pattern;

public class VestigeCap {
    private int someData = 0;
    private int winterSeason = Integer.MIN_VALUE;
    private long winterGiftsOpened;

    public int getWinterSeason() { return winterSeason; }
    public void setWinterSeason(int season, Player player) { winterSeason = season; sync(player); }
    public long getWinterGiftsOpened() { return winterGiftsOpened; }
    public void addWinterGift(Player player) {
        if (winterGiftsOpened < Long.MAX_VALUE) winterGiftsOpened++;
        setChallenge(27, getChallenge(27) == Integer.MAX_VALUE ? Integer.MAX_VALUE : getChallenge(27) + 1, player);
    }
    public static int totalVestiges = 27;
    private int[] challenges = new int[this.totalVestiges];
    private String coolDowned = "";
    private String biomesFound = "";
    private String damageDie = "";
    private String rareItems = "";
    private String monstersKilled = "";
    private String creaturesKilledAir = "";
    private String mobsTamed = "";
    private String foodEaten = "";

    private String loreComplete = "";
    private String tools = "";
    private String flowers = "";

    private Long coolDown = 0L;

    private String cats = "";
    private String goldenItems = "";
    private int chance = 0;
    private String randomEntity = "";
    private long chaosTime = 0;

    public long getCoolDown(){
        return coolDown;
    }
    private String commonChallenges = "";
    private String stellarChallenges = "";

    private String dimensions = "";
    private String dimensionsDir = "";
    private boolean debug = false;

    private String effects = "";
    private String bosses = "";
    private String music = "";
    private String templates = "";
    private String sea = "";
    private String friends = "";
    private boolean sleep = false;
    private long vip = 0;
    private long bindTime = 0;
    private long antiTp = 0;
    private double bindX = 0;
    private double bindY = 0;
    private double bindZ = 0;
    private boolean cheating = false;
    private String password = "";

    private static final Pattern PATTERN = Pattern.compile("minecraft:(\\w+)");
    private int pearls = 0;
    private int advancements = 0;
    private String headshots = "";
    private int soulIntegrity = 0;
    private String nightmareChallenge = "";
    private int soulDeaths = 0;
    private String ores = "";
    private Long bookCurse = 0L;
    private int[] colorNick = {};
    private int[] colorChat = {};

    public VestigeCap() {
    }

    public static final Codec<VestigeCap> CODEC = CompoundTag.CODEC.xmap(
            tag -> {
                VestigeCap cap = new VestigeCap();
                cap.deserializeNBT(null, tag);
                return cap;
            },
            cap -> cap.serializeNBT(null)
    );

    public static final MapCodec<VestigeCap> MAP_CODEC = MapCodec.assumeMapUnsafe(CODEC);

    public void setSomeData(int value) { this.someData = value; }
    public int getSomeData() { return this.someData; }

    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("someData", someData);
        saveNBT(nbt);
        return nbt;
    }

    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        this.someData = nbt.getIntOr("someData", 0);
        loadNBT(nbt);
    }

    public void setSleep(boolean slept){
        sleep = slept;
    }

    public boolean getSleep(){
        return sleep;
    }

    public void addPearl(Player player){
        pearls += 1;
        sync(player);
    }

    public int getPearls(){
        return pearls;
    }

    public void addDimension(Player player,String dim, String nameSpace){
        if(VPUtil.notContains(dimensions,dim)){
            dimensions += dim + ",";
            dimensionsDir += nameSpace + ",";
            sync(player);
        }
    }

    public void addMusic(String musicDisk, Player player){
        if(VanillaChallenges.counts(22,musicDisk,player) && VPUtil.notContains(music,musicDisk) && !hasCoolDown(22)) {
            this.music += musicDisk + ",";
            setChallenge(22,player);
        }
    }

    public void addTemplate(String template, Player player){
        if(VanillaChallenges.counts(21,template,player) && VPUtil.notContains(templates,template) && !hasCoolDown(21)) {
            this.templates += template + ",";
            setChallenge(21,player);
        }
    }

    public void addHeadshot(String entity, Player player){
        if(VanillaChallenges.counts(25,entity,player) && VPUtil.notContains(headshots,entity) && !hasCoolDown(25)) {
            this.headshots += entity + ",";
            setChallenge(25,player);
        }
    }

    public String getHeadshots(){
        return headshots;
    }

    public void addSea(String seaElement, Player player){
        if(VanillaChallenges.counts(24,seaElement,player) && VPUtil.notContains(sea,seaElement) && !hasCoolDown(24)) {
            this.sea += seaElement + ",";
            setChallenge(24,player);
            if(player.getRandom().nextDouble() < VPUtil.getChance(0.01d,player))
                VPUtil.giveStack(new ItemStack(ModItems.FLIRTY_JELLYFISH.get()),player);
        }
    }

    public String getDimensions(){
        return dimensions;
    }

    public List<String> getDimensionList(){
        List<String> dimList = new ArrayList<>();
        for(String name: dimensions.split(",")){
            dimList.add(name);
        }
        return dimList;
    }

    public List<String> getDimensionDirList(){
        List<String> dimList = new ArrayList<>();
        for(String name: dimensionsDir.split(",")){
            dimList.add(name);
        }
        return dimList;
    }

    public List<String> getRandomDimension(){
        Random random = new Random();
        int numba = random.nextInt(getDimensionList().size());
        List<String> list = new ArrayList<>();
        list.add(getDimensionDirList().get(numba));
        list.add(getDimensionList().get(numba));
        return list;
    }

    public long getChaosTime(){
        return chaosTime;
    }
    public void setChaosTime(long number,Player player){
        chaosTime = number;
        sync(player);
    }
    public void setChance(int number){
        this.chance = number;
    }
    public void setChance(){
        this.chance += ConfigHandler.stellarChanceIncrease.get();
    }
    public int getChance(){
        return chance;
    }
    public void addCommonChallenge(Player player, int number){
        if(getCommonChallenges() >= 1 && getLore(player,3))
            addLore(player,4);
        if (commonChallenges.isEmpty()) {
            addLore(player,3);
        }
        if(VPUtil.notContains(commonChallenges,number+"")){
            commonChallenges += number + ",";
            sync(player);
        }
    }

    public void addStellarChallenge(Player player, int number){
        if(stellarChallenges.isEmpty())
            addLore(player,7);
        if(VPUtil.notContains(stellarChallenges, Integer.toString(number))){
            stellarChallenges += number + ",";
            sync(player);
        }
        checkInfiniteRefresher(player);
    }

    public void checkInfiniteRefresher(Player player) {
        if (!(player instanceof ServerPlayer) || !VPUtil.notContains(loreComplete, "9")) return;
        String[] completed = stellarChallenges.split(",");
        boolean[] required = new boolean[27];
        for (String id : completed) {
            try {
                int number = Integer.parseInt(id);
                if (number >= 1 && number <= 26) required[number] = true;
            } catch (NumberFormatException ignored) {}
        }
        for (int number = 1; number <= 26; number++) if (!required[number]) return;
        addLore(player, 9);
    }

    private String countedCommon, countedStellar;
    private int commonCount, stellarCount;

    public int getCommonChallenges() {
        if (!commonChallenges.equals(countedCommon)) {
            commonCount = commonChallenges.isEmpty() ? 0 : commonChallenges.split(",").length;
            countedCommon = commonChallenges;
        }
        return commonCount;
    }

    public int getStellarChallenges() {
        if (!stellarChallenges.equals(countedStellar)) {
            stellarCount = stellarChallenges.isEmpty() ? 0 : stellarChallenges.split(",").length;
            countedStellar = stellarChallenges;
        }
        return stellarCount;
    }

    public void addLore(Player player, int number){
        if(!loreComplete.contains(number+"")){
            loreComplete += number + ",";
            sendLore(player, number);
            sync(player);
            if(number == 9)
                VPUtil.giveStack(new ItemStack(ModItems.INFINITE_REFRESHER.get()), player);
        }
    }

    public boolean getLore(Player player,int number){
        if(loreComplete.contains(number+""))
            return true;
        return false;
    }

    public String getAllLore(){
        return loreComplete;
    }

    public void setRandomEntity(EntityType type, Player player){
        randomEntity = type.getDescriptionId();
        sync(player);
    }
    public String getRandomEntity(){
        return randomEntity;
    }

    public void giveVestige(Player player, int vp){
        if(!hasCoolDown(vp)){
            if(player.level().isClientSide())
                return;
            setChallenge(vp,0,player);
            addCoolDown(vp,player);
            clearProgress(vp,player);
            ItemStack stack = vestige(vp, player);
            VPUtil.giveStack(stack,player);
            VPUtil.play(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
            /*if(!password.isEmpty())
                LeaderboardUtil.addChallenge(player, vp, password);*/
            if(new Random().nextDouble() < VPUtil.getChance(ConfigHandler.mysteryChestChallengeChance.get(),player)){
                ItemStack chest = new ItemStack(ModItems.MYSTERY_CHEST.get(),1 + new Random().nextInt(9));
                VPUtil.setNbt(chest,"VPOpen",0);
                VPUtil.giveStack(chest,player);
            }
        }
    }

    public void addTimeCd(long time, Player player){
        this.coolDown = time;
        sync(player);
    }

    public long getTimeCd(){
        return this.coolDown;
    }

    public void addCoolDown(int vp,Player player){
        if(!hasCoolDown(vp)) {
            this.coolDowned += vp + ",";
            sync(player);
        }
    }

    public String getDamageDie(){
        return damageDie;
    }
    public String getrareItems(){
        return rareItems;
    }

    public void clearCoolDown(Player player){
        this.coolDowned = "";
        sync(player);
    }

    public boolean hasCoolDown(int vp){
        for(String element: coolDowned.split(",")){
            if (element.equals(Integer.toString(vp)))
                return true;
        }
        return false;
    }
    public String getGoldenItems(){
        return this.goldenItems;
    }
    public void addGold(String gold, Player player){
        if(VanillaChallenges.counts(9,gold,player) && VPUtil.notContains(goldenItems,gold)) {
            this.goldenItems += gold + ",";
            sync(player);
        }
    }
    public void addFriend(String friend, Player player){
        if(VPUtil.notContains(friends,friend)) {
            this.friends += friend + ",";
            sync(player);
        }
    }
    public void removeFriend(String friend, Player player){
        List<String> list = new ArrayList<>(List.of(friends.split(",")));
        list.remove(friend);
        friends = "";
        for(String element: list){
            friends += element+",";
        }
        sync(player);
    }

    public void removeAllFriends(Player player){
        friends = "";
        sync(player);
    }

    public String getFriends(){
        return friends;
    }
    public void addCat(String cat, Player player){
        if(VanillaChallenges.counts(8,cat,player) && VPUtil.notContains(cats,cat) && !hasCoolDown(8)) {
            this.cats += cat + ",";
            setChallenge(8,player);
        }
    }

    public void addEffect(String effect, Player player){
        if(VPUtil.isEffectCounted(effect) && VanillaChallenges.counts(17,effect,player) && VPUtil.notContains(effects,effect) && !hasCoolDown(17)) {
            this.effects += effect + ",";
            setChallenge(17,player);
        }
    }
    public void addBiome(Player player){
        Identifier key = VPUtil.getCurrentBiome(player);
        if(key != null) {
            //String biomeName = key.toDebugFileName();
            String biomeName = key.getPath();
            if ((!VanillaChallenges.enabled(player) || VanillaChallenges.isVanillaBiome(key)) && VPUtil.notContains(biomesFound,biomeName) && !hasCoolDown(3)) {
                this.biomesFound += biomeName + ",";
                setChallenge(3, player);
            }
        }
    }

    public void addFlower(String flower, Player player){
        if(VanillaChallenges.counts(16,flower,player) && VPUtil.notContains(flowers,flower) && !hasCoolDown(16)) {
            this.flowers += flower + ",";
            setChallenge(16, player);
        }
    }

    public void addCreatureKilledAir(String name, Player player){
        if(VanillaChallenges.counts(1,name,player) && VPUtil.notContains(creaturesKilledAir,name) && !hasCoolDown(1)) {
            this.creaturesKilledAir += name + ",";
            setChallenge(1,player);
        }
    }

    public void addDamageDie(String damage, Player player){
        if(VanillaChallenges.counts(11,damage,player) && VPUtil.notContains(damageDie,damage) && !hasCoolDown(11)) {
            this.damageDie += damage + ",";
            setChallenge(11,player);
        }
    }

    public void addrareItems(String item, Player player){
        if (VanillaChallenges.counts(13,item,player) && VPUtil.notContains(rareItems,item) && !hasCoolDown(13)) {
            this.rareItems += item + ",";
            setChallenge(13, player);
        }
    }

    public void addMonsterKill(String monster, Player player){
        if(VanillaChallenges.counts(2,monster,player) && VPUtil.notContains(monstersKilled,monster) && !hasCoolDown(2)) {
            this.monstersKilled += monster + ",";
            setChallenge(2,player);
        }
    }

    public String getBosses(){
        return bosses;
    }

    public String getMusic(){
        return music;
    }
    public String getTemplates(){
        return templates;
    }
    public String getSea(){
        return sea;
    }

    public void addBossKill(String monster, Player player){
        if(VanillaChallenges.counts(15,monster,player) && VPUtil.notContains(bosses,monster) && !hasCoolDown(15)) {
            this.bosses += monster + ",";
            setChallenge(15,player);
        }
    }

    public double getGoldenChance(){
        double chance = 10;
        if(!goldenItems.isEmpty()) {
            for (String gold : goldenItems.split(","))
                chance += 1;
        }
        return chance;
    }

    public String getMonstersKilled(){
        return monstersKilled;
    }
    public String getBiomesFound(){
        return biomesFound;
    }
    public String getFoodEaten(){
        return foodEaten;
    }
    public String getTools(){
        return tools;
    }
    public String getFlowers(){
        return flowers;
    }
    public String getEffects(){
        return effects;
    }

    public void addMobTame(String mob, Player player){
        if(TameChallenge.counts(mob) && VanillaChallenges.counts(20,mob,player) && VPUtil.notContains(mobsTamed,mob) && !hasCoolDown(20)) {
            this.mobsTamed += mob + ",";
            setChallenge(20,player);
        }
    }

    public void addFood(String food, Player player){
        if(VanillaChallenges.counts(6,food,player) && VPUtil.notContains(foodEaten,food) && !hasCoolDown(6)) {
            this.foodEaten += food + ",";
            setChallenge(6,player);
        }
    }

    public void addTool(String tool, Player player){
        if(VPUtil.notContains(tools,tool) && !hasCoolDown(10)) {
            this.tools += tool + ",";
            setChallenge(10,player);
        }
    }

    public String getMobsTamed(){
        return mobsTamed;
    }
    public void clearProgress(int vp,Player player){
        switch (vp){
            case 1:{
                creaturesKilledAir = "";
                break;
            }
            case 2:{
                monstersKilled = "";
                break;
            }
            case 3:{
                biomesFound = "";
                break;
            }
            case 6:{
                foodEaten = "";
                break;
            }
            case 8:{
                cats = "";
                break;
            }
            case 9:{
                goldenItems = "";
                break;
            }
            case 10:{
                tools = "";
                break;
            }
            case 11:{
                damageDie = "";
                break;
            }
            case 13:{
                rareItems = "";
                break;
            }
            case 14:{
                chaosTime = System.currentTimeMillis();
                randomEntity = VPUtil.getRandomEntity().getDescriptionId();
                break;
            }
            case 15:{
                bosses = "";
                break;
            }
            case 16:{
                flowers = "";
                break;
            }
            case 17:{
                effects = "";
                break;
            }
            case 20:{
                mobsTamed = "";
                break;
            }
            case 21:{
                templates = "";
                break;
            }
            case 22:{
                music = "";
                break;
            }
            case 24:{
                sea = "";
                break;
            }
            case 25:{
                headshots = "";
                break;
            }
            case 26:{
                ores = "";
                break;
            }
            default: break;
        }
        setChallenge(vp,0,player);
        sync(player);
    }

    public void failChallenge(int vp,Player player){
        setChallenge(vp,0,player);
        clearProgress(vp,player);
        addCoolDown(vp,player);
    }

    public void clearAllProgress(Player player){
        mobsTamed = "";
        monstersKilled = "";
        biomesFound = "";
        rareItems = "";
        damageDie = "";
        creaturesKilledAir = "";
        coolDowned = "";
        foodEaten = "";
        loreComplete = "";
        coolDown = 0L;
        tools = "";
        flowers = "";
        cats = "";
        goldenItems = "";
        for(int i = 1; i < totalVestiges+1; i++){
            setChallenge(i,0,player);
        }
        chance = 10;
        chaosTime = System.currentTimeMillis();
        randomEntity = VPUtil.getRandomEntity().getDescriptionId();
        commonChallenges = "";
        stellarChallenges = "";
        dimensions = "";
        dimensionsDir = "";
        effects = "";
        bosses = "";
        music = "";
        templates = "";
        sea = "";
        vip = 0;
        pearls = 0;
        advancements = 0;
        headshots = "";
        nightmareChallenge = "";
        soulDeaths = 0;
        ores = "";
        sync(player);
    }

    public static int getMaximum(int number,Player player){
        if (number == 27) {
            int reduce = ServerConfig.getChallengeReduceByNumber(number);
            return com.pyding.vp.entity.winter.WinterRules.challengeMaximum(reduce, ServerConfig.reduceChallengesPercent.get());
        }
        //boolean leaderboard = LeaderboardUtil.isLeaderboardsActive(player);
        return reduceMaximum(baseMaximum(number), ServerConfig.getChallengeReduceByNumber(number), ServerConfig.reduceChallengesPercent.get());
    }

    static int reduceMaximum(double base, int reduce, boolean percent){
        if(!percent)
            return (int) base - reduce;
        if(reduce >= 100)
            return 0;
        int maximum = (int) (base * (100 - reduce) / 100);
        // Rounding down to 0 would make the challenge impossible to complete.
        return base >= 1 ? Math.max(1, maximum) : maximum;
    }

    private static double baseMaximum(int number){
        return switch (number) {
            case 1 -> entities(1, VPUtil.getEntitiesList()) / 10d;
            case 2 -> entities(2, VPUtil.monsterList);
            case 3 -> ServerConfig.vanillaChallenges.get()
                    ? VPUtil.getBiomes().stream().filter(VanillaChallenges::isVanillaBiome).count() : VPUtil.getBiomes().size();
            case 4, 5 -> 100;
            case 6 -> VanillaChallenges.count(6, VPUtil.getEdibleItems());
            case 7 -> 15;
            case 8 -> 11;
            case 9 -> 8;
            case 10, 18 -> 20;
            case 11 -> VanillaChallenges.count(11, VPUtil.getDamageKinds());
            case 12 -> 10;
            case 13 -> VanillaChallenges.count(13, VPUtil.hashRares.stream().map(Item::getDescriptionId).toList());
            case 14 -> 6;
            case 15 -> entities(15, VPUtil.bossList);
            case 16 -> VanillaChallenges.count(16, VPUtil.getFlowers());
            case 17 -> VanillaChallenges.count(17, VPUtil.getEffects().stream().map(MobEffect::getDescriptionId).toList());
            case 19 -> 1000000;
            case 20 -> entities(20, TameChallenge.getTypes());
            case 21 -> VanillaChallenges.count(21, VPUtil.getTemplates());
            case 22 -> VanillaChallenges.count(22, VPUtil.getMusicDisks());
            case 23 -> 8;
            case 24 -> VPUtil.getSeaSize() - VPUtil.getSeaList().size() + VanillaChallenges.count(24, VPUtil.getSeaList());
            case 25 -> Math.min(entities(25, VPUtil.monsterList), 10 + entities(25, VPUtil.monsterList) / 5);
            case 26 -> VanillaChallenges.count(26, VPUtil.getOres());
            default -> 0;
        };
    }

    private static int entities(int number, List<EntityType<?>> types){
        return VanillaChallenges.count(number, types.stream().map(EntityType::getDescriptionId).toList());
    }

    /** Drops progress made with modded elements after the vanilla mode was turned on. */
    private void pruneToVanilla(){
        creaturesKilledAir = pruneToVanilla(1, creaturesKilledAir);
        monstersKilled = pruneToVanilla(2, monstersKilled);
        biomesFound = pruneToVanilla(3, biomesFound);
        foodEaten = pruneToVanilla(6, foodEaten);
        cats = pruneToVanilla(8, cats);
        goldenItems = VanillaChallenges.prune(9, goldenItems);
        damageDie = pruneToVanilla(11, damageDie);
        rareItems = pruneToVanilla(13, rareItems);
        bosses = pruneToVanilla(15, bosses);
        flowers = pruneToVanilla(16, flowers);
        effects = pruneToVanilla(17, effects);
        mobsTamed = pruneToVanilla(20, mobsTamed);
        templates = pruneToVanilla(21, templates);
        music = pruneToVanilla(22, music);
        sea = pruneToVanilla(24, sea);
        headshots = pruneToVanilla(25, headshots);
        ores = pruneToVanilla(26, ores);
        if(!VanillaChallenges.isVanilla(14, randomEntity))
            randomEntity = VPUtil.getRandomEntity().getDescriptionId();
    }

    private String pruneToVanilla(int number, String collected){
        String kept = VanillaChallenges.prune(number, collected);
        int removed = count(collected) - count(kept);
        challenges[number-1] = Math.max(0, challenges[number-1] - removed);
        return kept;
    }

    /** Before the challenge was about taming it also counted peaceful mobs, which now would exceed the maximum. */
    private boolean pruneTamed(){
        StringBuilder kept = new StringBuilder();
        for(String mob: mobsTamed.split(","))
            if(TameChallenge.counts(mob)) kept.append(mob).append(",");
        int removed = count(mobsTamed) - count(kept.toString());
        if(removed <= 0) return false;
        mobsTamed = kept.toString();
        challenges[19] = Math.max(0, challenges[19] - removed);
        return true;
    }

    /** Drops the effects that were collected before they got into the blacklist. */
    private boolean pruneEffects(){
        StringBuilder kept = new StringBuilder();
        for(String effect: effects.split(","))
            if(VPUtil.isEffectCounted(effect)) kept.append(effect).append(",");
        int removed = count(effects) - count(kept.toString());
        if(removed <= 0) return false;
        effects = kept.toString();
        challenges[16] = Math.max(0, challenges[16] - removed);
        return true;
    }

    private static int count(String list){
        return list.isEmpty() ? 0 : list.split(",").length;
    }

    public static void initMaximum(Player player){
        Level level = player.level();
        VPUtil.initMonstersAndBosses(player);
        TameChallenge.init(player);
        VPUtil.initBiomes(player,level);
        VPUtil.initBuckets();
        VestigeCap cap = VPUtil.getCap(player);
        boolean pruned = cap.pruneTamed() | cap.pruneEffects();
        if(VanillaChallenges.update(player) || pruned){
            if(VanillaChallenges.enabled(player))
                cap.pruneToVanilla();
            VPUtil.resync(cap, player);
            cap.sync(player);
        }
        for(int i = 1; i < totalVestiges+1; i++) {
            player.getPersistentData().putInt("VPMaxChallenge"+i,getMaximum(i,player));
        }
        VPUtil.sync(player);
    }

    public boolean getDebug(){
        return debug;
    }
    public void setDebug(Player player){
        if(debug)
            debug = false;
        else debug = true;
        sync(player);
    }

    public int getChallenge(int vp) {
        if (vp >= 1 && vp <= totalVestiges) {
            return challenges[vp-1];
        } else {
            return 0;
        }
    }

    public void setChallenge(int vp, int value, Player player) {
        if (vp >= 1 && vp <= totalVestiges && !hasCoolDown(vp)) {
            challenges[vp-1] = value;
        } //else player.sendSystemMessage(Component.literal("Wait more ").append(Component.literal((VPUtil.formatMilliseconds(4*24*60*60*1000-(System.currentTimeMillis() - this.getTimeCd()))))));
        sync(player);
    }

    public void setChallenge(int vp, Player player) {
        if (vp >= 1 && vp <= totalVestiges && !hasCoolDown(vp)) {
            challenges[vp-1] += 1;
        }
        sync(player);
        VPUtil.resync(this,player);
    }

    public void copyNBT(VestigeCap source){
        challenges = source.challenges.clone();
        winterSeason = source.winterSeason;
        winterGiftsOpened = source.winterGiftsOpened;
        coolDowned = source.coolDowned;
        biomesFound = source.biomesFound;
        damageDie = source.damageDie;
        rareItems = source.rareItems;
        monstersKilled = source.monstersKilled;
        foodEaten = source.foodEaten;
        loreComplete = source.loreComplete;
        coolDown = source.coolDown;
        tools = source.tools;
        mobsTamed = source.mobsTamed;
        chance = source.chance;
        cats = source.cats;
        goldenItems = source.goldenItems;
        chaosTime = source.chaosTime;
        randomEntity = source.randomEntity;
        commonChallenges = source.commonChallenges;
        stellarChallenges = source.stellarChallenges;
        dimensions = source.dimensions;
        dimensionsDir = source.dimensionsDir;
        debug = source.debug;
        effects = source.effects;
        bosses = source.bosses;
        flowers = source.flowers;
        creaturesKilledAir = source.creaturesKilledAir;
        music = source.music;
        templates = source.templates;
        sea = source.sea;
        pearls = source.pearls;
        sleep = source.sleep;
        friends = source.friends;
        vip = source.vip;
        antiTp = source.antiTp;
        bindTime = source.bindTime;
        bindX = source.bindX;
        bindY = source.bindY;
        bindZ = source.bindZ;
        cheating = source.cheating;
        password = source.password;
        advancements = source.advancements;
        headshots = source.headshots;
        soulIntegrity = source.soulIntegrity;
        nightmareChallenge = source.nightmareChallenge;
        soulDeaths = source.soulDeaths;
        ores = source.ores;
        bookCurse = source.bookCurse;
        colorNick = source.colorNick;
        colorChat = source.colorChat;
    }

    public void saveNBT(CompoundTag nbt){
        for(int i = 0; i < totalVestiges; i++){
            nbt.putInt("challenge"+i,challenges[i]);
        }
        nbt.putInt("VPWinterSeason", winterSeason);
        nbt.putLong("VPWinterGiftsOpened", winterGiftsOpened);
        nbt.putString("VPCoolDowned",coolDowned);
        nbt.putString("VPBiomesFound",biomesFound);
        nbt.putString("VPDamageDie",damageDie);
        nbt.putString("VPrareItems",rareItems);
        nbt.putString("VPMonstersKilled",monstersKilled);
        nbt.putString("VPFoodEaten",foodEaten);
        nbt.putString("VPLore",loreComplete);
        nbt.putLong("VPCoolDown",coolDown);
        nbt.putString("VPTools",tools);
        nbt.putString("VPMobs",mobsTamed);
        nbt.putString("VPFlowers",flowers);
        nbt.putInt("VPChance",chance);
        nbt.putString("VPCats",cats);
        nbt.putString("VPGold",goldenItems);
        nbt.putString("VPRandomEntity",randomEntity);
        nbt.putLong("VPCT",chaosTime);
        nbt.putString("VPCC",commonChallenges);
        nbt.putString("VPSC",stellarChallenges);
        nbt.putString("VPDimensions",dimensions);
        nbt.putString("VPDimensionsDir",dimensionsDir);
        nbt.putBoolean("VPDebug",debug);
        nbt.putString("VPEffects",effects);
        nbt.putString("VPBosses",bosses);
        nbt.putString("VPAir",creaturesKilledAir);
        nbt.putString("VPMusic",music);
        nbt.putString("VPTemplate",templates);
        nbt.putString("VPSea",sea);
        nbt.putString("VPFriends",friends);
        nbt.putBoolean("VPSlept",sleep);
        nbt.putInt("VPPearls",pearls);
        nbt.putLong("VPVIP",vip);
        nbt.putLong("VPAntiTP",antiTp);
        nbt.putLong("VPBind",bindTime);
        nbt.putDouble("VPBindX",bindX);
        nbt.putDouble("VPBindY",bindY);
        nbt.putDouble("VPBindZ",bindZ);
        nbt.putBoolean("VPCheating",cheating);
        nbt.putString("VPPassword",password);
        nbt.putInt("VPAdv",advancements);
        nbt.putString("VPHeadshots",headshots);
        nbt.putInt("VPSI",soulIntegrity);
        nbt.putString("VPNChall",nightmareChallenge);
        nbt.putInt("VPSD",soulDeaths);
        nbt.putString("VPOre",ores);
        nbt.putLong("VPBookCurse",bookCurse);
        nbt.putIntArray("VPColorN",colorNick);
        nbt.putIntArray("VPColorC",colorChat);
    }

    public void loadNBT(CompoundTag nbt){
        for(int i = 0; i < totalVestiges; i++){
            challenges[i] = nbt.getIntOr("challenge"+i, 0);
        }
        winterSeason = nbt.getIntOr("VPWinterSeason", Integer.MIN_VALUE);
        winterGiftsOpened = nbt.getLongOr("VPWinterGiftsOpened", 0L);
        coolDowned = nbt.getStringOr("VPCoolDowned", "");
        biomesFound = nbt.getStringOr("VPBiomesFound", "");
        damageDie = nbt.getStringOr("VPDamageDie", "");
        rareItems = nbt.getStringOr("VPrareItems", "");
        monstersKilled = nbt.getStringOr("VPMonstersKilled", "");
        foodEaten = nbt.getStringOr("VPFoodEaten", "");
        loreComplete = nbt.getStringOr("VPLore", "");
        coolDown = nbt.getLongOr("VPCoolDown", 0L);
        tools = nbt.getStringOr("VPTools", "");
        mobsTamed = nbt.getStringOr("VPMobs", "");
        flowers = nbt.getStringOr("VPFlowers", "");
        chance = nbt.getIntOr("VPChance", 0);
        cats = nbt.getStringOr("VPCats", "");
        goldenItems = nbt.getStringOr("VPGold", "");
        randomEntity = nbt.getStringOr("VPRandomEntity", "");
        chaosTime = nbt.getLongOr("VPCT", 0L);
        commonChallenges = nbt.getStringOr("VPCC", "");
        stellarChallenges = nbt.getStringOr("VPSC", "");
        dimensions = nbt.getStringOr("VPDimensions", "");
        dimensionsDir = nbt.getStringOr("VPDimensionsDir", "");
        debug = nbt.getBooleanOr("VPDebug", false);
        effects = nbt.getStringOr("VPEffects", "");
        bosses = nbt.getStringOr("VPBosses", "");
        creaturesKilledAir = nbt.getStringOr("VPAir", "");
        music = nbt.getStringOr("VPMusic", "");
        templates = nbt.getStringOr("VPTemplate", "");
        sea = nbt.getStringOr("VPSea", "");
        friends = nbt.getStringOr("VPFriends", "");
        pearls = nbt.getIntOr("VPPearls", 0);
        sleep = nbt.getBooleanOr("VPSlept", false);
        vip = nbt.getLongOr("VPVIP", 0L);
        antiTp = nbt.getLongOr("VPAntiTP", 0L);
        bindTime = nbt.getLongOr("VPBind", 0L);
        bindX = nbt.getDoubleOr("VPBindX", 0.0D);
        bindY = nbt.getDoubleOr("VPBindY", 0.0D);
        bindZ = nbt.getDoubleOr("VPBindZ", 0.0D);
        cheating = nbt.getBooleanOr("VPCheating", false);
        password = nbt.getStringOr("VPPassword", "");
        advancements = nbt.getIntOr("VPAdv", 0);
        headshots = nbt.getStringOr("VPHeadshots", "");
        soulIntegrity = nbt.getIntOr("VPSI", 0);
        nightmareChallenge = nbt.getStringOr("VPNChall", "");
        soulDeaths = nbt.getIntOr("VPSD", 0);
        ores = nbt.getStringOr("VPOre", "");
        bookCurse = nbt.getLongOr("VPBookCurse", 0L);
        colorNick = nbt.getIntArray("VPColorN").orElseGet(() -> new int[0]);
        colorChat = nbt.getIntArray("VPColorC").orElseGet(() -> new int[0]);
    }

    private static final Map<ServerPlayer, CompoundTag> LAST_CAP_SYNC = new WeakHashMap<>();

    /** The client drops its copy on respawn and dimension change, so the next sync must not be skipped. */
    public static void forgetSync(ServerPlayer player) {
        LAST_CAP_SYNC.remove(player);
    }

    public void sync(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (getVip() < System.currentTimeMillis()) setVip(0);
        CompoundTag nbt = new CompoundTag();
        saveNBT(nbt);
        VPUtil.updatePowerList(player);
        // Server-side capability setters can call this repeatedly; avoid sending identical snapshots.
        if (!nbt.equals(LAST_CAP_SYNC.get(serverPlayer))) {
            SendPlayerCapaToClient packet = new SendPlayerCapaToClient(nbt);
            LAST_CAP_SYNC.put(serverPlayer, packet.tag());
            PacketHandler.sendToClient(packet, serverPlayer);
        }
    }

    public void sendLore(Player player, int number){
        if(player instanceof ServerPlayer serverPlayer && ConfigHandler.lore.get())
            PacketHandler.sendToClient(new LorePacket(number),serverPlayer);
    }

    public ItemStack vestige(int vp, Player player){
        ItemStack stack;
        switch (vp){
            case 1: {
                stack = new ItemStack(ModItems.ANEMOCULUS.get());
                break;
            }
            case 2: {
                stack = new ItemStack(ModItems.CROWN.get());
                break;
            }
            case 3: {
                stack = new ItemStack(ModItems.ATLAS.get());
                break;
            }
            case 4: {
                stack = new ItemStack(ModItems.KILLER.get());
                break;
            }
            case 5: {
                stack = new ItemStack(ModItems.MASK.get());
                break;
            }
            case 6: {
                stack = new ItemStack(ModItems.DONUT.get());
                break;
            }
            case 7: {
                stack = new ItemStack(ModItems.MARK.get());
                break;
            }
            case 8: {
                stack = new ItemStack(ModItems.EARS.get());
                break;
            }
            case 9: {
                stack = new ItemStack(ModItems.MIDAS.get());
                break;
            }
            case 10: {
                stack = new ItemStack(ModItems.ANOMALY.get());
                break;
            }
            case 11: {
                stack = new ItemStack(ModItems.ARMOR.get());
                break;
            }
            case 12: {
                stack = new ItemStack(ModItems.BOOK.get());
                break;
            }
            case 13: {
                stack = new ItemStack(ModItems.PRISM.get());
                break;
            }
            case 14: {
                stack = new ItemStack(ModItems.CHAOS.get());
                break;
            }
            case 15: {
                stack = new ItemStack(ModItems.DEVOURER.get());
                break;
            }
            case 16: {
                stack = new ItemStack(ModItems.FLOWER.get());
                break;
            }
            case 17:{
                stack = new ItemStack(ModItems.CATALYST.get());
                break;
            }
            case 18:{
                stack = new ItemStack(ModItems.BALL.get());
                break;
            }
            case 19:{
                stack = new ItemStack(ModItems.TRIGON.get());
                break;
            }
            case 20:{
                stack = new ItemStack(ModItems.SOULBLIGHTER.get());
                break;
            }
            case 21:{
                stack = new ItemStack(ModItems.RUNE.get());
                break;
            }
            case 22:{
                stack = new ItemStack(ModItems.LYRA.get());
                break;
            }
            case 23:{
                stack = new ItemStack(ModItems.PEARL.get());
                break;
            }
            case 24:{
                stack = new ItemStack(ModItems.WHIRLPOOL.get());
                break;
            }
            case 25:{
                stack = new ItemStack(ModItems.ARCHLINX.get());
                break;
            }
            case 26:{
                stack = new ItemStack(ModItems.TREASURE.get());
                break;
            }
            case 27:{
                stack = new ItemStack(ModItems.SNOWFLAKE.get());
                break;
            }
            case 666:{
                stack = new ItemStack(ModItems.NIGHTMARE_DEVOURER.get());
                break;
            }
            default: {
                stack = new ItemStack(ModItems.STELLAR.get());
                break;
            }
        }
        if(player instanceof ServerPlayer serverPlayer && !stack.isEmpty())
            PacketHandler.sendToClient(new ItemAnimationPacket(stack.copy()),serverPlayer);
        double stellarChance = getChance();
        Random random = new Random();
        if(VPUtil.getSet(player) == 9)
            stellarChance += 5;
        if(getVip() > System.currentTimeMillis())
            stellarChance += 10;
        if(LeaderboardUtil.hasGoldenName(player.getUUID(),player))
            stellarChance += 10;
        if(random.nextDouble() < VPUtil.getChance(stellarChance/100,player)){
            if(stellarChance >= 200){
                Vestige.setDoubleStellar(stack,player);
            }
            Vestige.setStellar(stack,player);
            setChance(ConfigHandler.stellarChanceIncrease.get());
            addStellarChallenge(player,vp);
            if(random.nextDouble() < VPUtil.getChance(ConfigHandler.refresherChance.get(),player))
                VPUtil.giveStack(new ItemStack(ModItems.REFRESHER.get()),player);
        } else {
            setChance();
            addCommonChallenge(player,vp);
        }
        return stack;
    }

    public long getVip() {
        return vip;
    }

    public void setVip(long vip) {
        if(this.vip > 0 && this.vip > System.currentTimeMillis()){
            this.vip += vip-System.currentTimeMillis();
        } else this.vip = vip;
    }

    public long getBindTime() {
        return bindTime;
    }

    public void setBindTime(long bindTime) {
        this.bindTime = bindTime;
    }

    public long getAntiTp() {
        return antiTp;
    }

    public void setAntiTp(long antiTp) {
        this.antiTp = antiTp;
    }

    public double getBindX() {
        return bindX;
    }

    public void setBindX(double bindX) {
        this.bindX = bindX;
    }

    public double getBindY() {
        return bindY;
    }

    public void setBindY(double bindY) {
        this.bindY = bindY;
    }

    public double getBindZ() {
        return bindZ;
    }

    public void setBindZ(double bindZ) {
        this.bindZ = bindZ;
    }

    public boolean isCheating() {
        return cheating;
    }

    public void setCheating(boolean cheating) {
        this.cheating = cheating;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getAdvancements() {
        return advancements;
    }

    public void addAdvancement(Player player) {
        this.advancements += 1;
        sync(player);
    }

    public void setAdvancement(Player player, int amount) {
        this.advancements = amount;
        sync(player);
    }

    public int getSoulIntegrity() {
        return soulIntegrity;
    }

    public void setSoulIntegrity(int soulIntegrity) {
        this.soulIntegrity = soulIntegrity;
    }

    public String getNightmareChallenge() {
        return nightmareChallenge;
    }

    public void addNightmareChallenge(int numb, Player player) {
        if(VPUtil.notContains(nightmareChallenge,numb+"")) {
            this.nightmareChallenge += numb + ",";
            if(nightmareChallenge.split(",").length >= 7 && !player.level().isClientSide()){
                nightmareChallenge = "";
                ItemStack stack = vestige(666, player);
                VPUtil.giveStack(stack,player);
                VPUtil.play(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
                /*if(!password.isEmpty())
                    LeaderboardUtil.addChallenge(player, 666, password);*/
                if(new Random().nextDouble() < VPUtil.getChance(ConfigHandler.mysteryChestChallengeChance.get(),player)){
                    ItemStack chest = new ItemStack(ModItems.MYSTERY_CHEST.get(),1 + new Random().nextInt(63));
                    VPUtil.setNbt(chest,"VPOpen",0);
                    VPUtil.giveStack(chest,player);
                }
            }
            sync(player);
        }
    }

    public int getSoulDeaths() {
        return soulDeaths;
    }

    public void increaseSoulDeaths(Player player) {
        this.soulDeaths += 1;
        sync(player);
    }

    public void addOre(String block, Player player){
        if(VanillaChallenges.counts(26,block,player) && VPUtil.notContains(ores,block) && !hasCoolDown(26)){
            ores += block + ",";
            int mined = ores.split(",").length;
            if(getChallenge(26) < mined-1)
                setChallenge(26,mined-1,player);
            setChallenge(26,player);
        }
    }

    public String getOres(){
        return ores;
    }

    public Long getBookCurse() {
        return bookCurse;
    }

    public void setBookCurse(Long bookCurse, Player player) {
        this.bookCurse = bookCurse;
        sync(player);
    }

    public int[] getColorNick() {
        return colorNick;
    }

    public void setColorNick(int[] colorNick) {
        this.colorNick = colorNick;
    }

    public int[] getColorChat() {
        return colorChat;
    }

    public void setColorChat(int[] colorChat) {
        this.colorChat = colorChat;
    }
}
