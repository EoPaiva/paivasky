"""Cria o perfil inventado que o visualizador mostra como exemplo e que os testes usam. Nenhum dado é de um jogador real."""
import json, random, sys
r = random.Random(7)
MAX = {'farming': 60, 'mining': 60, 'combat': 60, 'enchanting': 60, 'taming': 60, 'foraging': 54, 'fishing': 50, 'alchemy': 50, 'carpentry': 50,
       'hunting': 50, 'runecrafting': 25, 'social': 25}
LV = {'farming': (44, 31e6), 'mining': (60, 141e6), 'combat': (57, 93e6), 'enchanting': (60, 118e6), 'taming': (50, 55.2e6), 'foraging': (26, 2.4e6),
      'fishing': (38, 17.4e6), 'alchemy': (50, 58e6), 'carpentry': (33, 9.8e6), 'hunting': (17, 6e5), 'runecrafting': (12, 9e3), 'social': (9, 4e3)}

def level(k):
    lv, xp = LV[k]
    top = lv >= MAX[k]
    need = 0 if top else round(xp * 0.09)
    return dict(level=lv, maxLevel=MAX[k], xp=xp, progress=1 if top else 0.42, xpCurrent=0 if top else round(need * 0.42), xpForNext=need)

def slayer(xp, lv, top, nxt, kills):
    return dict(xp=xp, level=lv, maxLevel=top, progress=0.5, xpForNext=nxt, bossKills={str(i + 1): n for i, n in enumerate(kills)}, bossAttempts={})

def floors(rows):
    return {str(f): dict(completions=n, fastestTime=t * 1000, fastestTimeS=(t + 12) * 1000, fastestTimeSPlus=p * 1000, bestScore=s, mobsKilled=n * 74)
            for f, n, t, p, s in rows}

def item(id, name, legacy, tier, lore=(), count=1, damage=0):
    return dict(id=legacy, count=count, damage=damage, skyblockId=id, uuid='', name=name, lore=[*lore, '', tier], enchantments={}, slot='')

member = dict(
    profileId='00000000-0000-4000-8000-000000000001', playerUuid='00000000-0000-4000-8000-0000000000aa', profileName='Mango',
    api=dict(inventories=True, collections=True, skills=True, vault=True, museum=False),
    skyblockXp=31742, purse=18_452_310, bankBalance=642_000_000, personalBank=50_000_000, cookieBuffActive=True,
    goods=[dict(p=p, k=k, **more) for p, k, more in [
        ('inventory', 'HYPERION', dict(t='§dHeroic Hyperion §6✪✪✪✪✪', c=dict(rarity_upgrades=1, hot_potato_count=15, upgrade_level=10), e=dict(sharpness=7, ultimate_wise=5),
                                       x=['IMPLOSION_SCROLL', 'WITHER_SHIELD_SCROLL', 'SHADOW_WARP_SCROLL'])),
        ('inventory', 'TERMINATOR', dict(t='§dSpiritual Terminator', c=dict(rarity_upgrades=1, hot_potato_count=10))), ('inventory', 'DIVAN_DRILL', dict(t='§dDivan\'s Drill')),
        ('inventory', 'ENCHANTED_DIAMOND', dict(n=64)), ('inventory', 'SUPERBOOM_TNT', dict(n=32)),
        ('armor', 'WISE_WITHER_BOOTS', dict(t='§6Ancient Storm\'s Boots', c=dict(rarity_upgrades=1, hot_potato_count=15))),
        ('armor', 'WISE_WITHER_LEGGINGS', dict(t='§6Ancient Storm\'s Leggings', c=dict(rarity_upgrades=1, hot_potato_count=10))),
        ('armor', 'WISE_WITHER_CHESTPLATE', dict(t='§6Ancient Storm\'s Chestplate', c=dict(hot_potato_count=6))), ('armor', 'DIAMOND_NECRON_HEAD', dict(t='§6Diamond Necron Head', b=True)),
        ('equipment', 'MOLTEN_NECKLACE', dict(t='§5Molten Necklace')), ('equipment', 'MOLTEN_CLOAK', dict(t='§5Molten Cloak', c=dict(rarity_upgrades=1))),
        ('ender_chest', 'ENCHANTED_GOLD', dict(n=448)), ('accessories', 'TARANTULA_RING', dict(t='§6Tarantula Ring', c=dict(rarity_upgrades=1))),
        ('accessories', 'SPEED_ARTIFACT', dict(t='§9Speed Artifact')), ('backpack_1', 'NECRON_HANDLE', dict(t='§5Necron\'s Handle'))]],
    museum=dict(value=3_912_004_110, done=400, max=647, wings=[dict(name=n, done=d, max=m, missing=x) for n, d, m, x in [
        ('combat', 151, 249, dict(ASPECT_OF_THE_DRAGON=[], TACTICIAN_SWORD=[])), ('farming', 70, 102, dict(MELON=['MELON_HELMET', 'MELON_CHESTPLATE', 'MELON_LEGGINGS', 'MELON_BOOTS'])),
        ('mining', 48, 76, dict(TITANIUM_DRILL_1=[])), ('fishing', 41, 70, dict(ROD_OF_THE_SEA=[])), ('foraging', 12, 27, {}), ('dungeoneering', 70, 98, dict(GIANTS_SWORD=[])),
        ('hunting', 8, 25, {}), ('special', 2, 48, {})]]),
    collections={'WHEAT': 1840221, 'CARROT_ITEM': 5210443, 'POTATO_ITEM': 4120987, 'PUMPKIN': 1190022, 'MELON': 8420113, 'SUGAR_CANE': 3120774, 'CACTUS': 902331,
                 'INK_SACK:3': 1200431, 'NETHER_STALK': 7420981, 'MUSHROOM_COLLECTION': 640221, 'COBBLESTONE': 3240112, 'COAL': 812004, 'IRON_INGOT': 512333,
                 'GOLD_INGOT': 6120345, 'DIAMOND': 1402231, 'MITHRIL_ORE': 4210776, 'GEMSTONE_COLLECTION': 42110345, 'UMBER': 210334, 'TUNGSTEN': 301221,
                 'ROTTEN_FLESH': 312004, 'BONE': 288120, 'ENDER_PEARL': 512778, 'BLAZE_ROD': 78120, 'LOG': 91223, 'FIG_LOG': 210554, 'RAW_FISH': 74221,
                 'MAGMA_FISH': 18220, 'INK_SACK': 40112, 'AGARICUS_CAP': 1204, 'TIMITE': 312},
    collectionTiers={'WHEAT': 11, 'CARROT_ITEM': 9, 'POTATO_ITEM': 9, 'MITHRIL_ORE': 9, 'GEMSTONE_COLLECTION': 11, 'DIAMOND': 9},
    craftedMinions={}, sacks={'ENCHANTED_DIAMOND': 4210, 'ENCHANTED_GOLD': 1883, 'FINE_RUBY_GEM': 912, 'FINE_JADE_GEM': 804, 'ENCHANTED_ENDER_PEARL': 7120,
                              'ENCHANTED_BONE': 2210, 'REVENANT_FLESH': 3120, 'TARANTULA_WEB': 1903, 'NULL_SPHERE': 2210,
                              'ENCHANTED_COAL': 612, 'SLUDGE_JUICE': 1220, 'GLACITE_JEWEL': 211, 'ENCHANTED_MITHRIL': 5211},
    pets=[dict(type=t, exp=x, active=a, tier=q, price=f'PET-{t}-{q}', xpTo100=25_353_230, heldItem=h, candyUsed=c, skin=k, level=l, maxLevel=m, progress=p, xpCurrent=round(p * 1.8e6), xpForNext=0 if l == m else 1.8e6, xpMaxLevel=25.3e6)
          for t, x, a, q, h, c, k, l, m, p in [
              ('GOLDEN_DRAGON', 214e6, True, 'LEGENDARY', 'DWARF_TURTLE_SHELMET', 0, None, 200, 200, 1), ('ENDER_DRAGON', 26e6, False, 'LEGENDARY', 'PET_ITEM_TEXTBOOK', 0, None, 100, 100, 1),
              ('BLACK_CAT', 27e6, False, 'MYTHIC', 'PET_ITEM_LUCKY_CLOVER', 0, 'BLACK_CAT_ONYX', 100, 100, 1), ('SCATHA', 9.4e6, False, 'LEGENDARY', None, 0, None, 84, 100, 0.31),
              ('MOLE', 4.1e6, False, 'EPIC', 'PET_ITEM_ALL_SKILLS_BOOST_COMMON', 10, None, 78, 100, 0.77), ('BLAZE', 26e6, False, 'LEGENDARY', 'PET_ITEM_TIER_BOOST', 0, None, 100, 100, 1),
              ('ELEPHANT', 30e6, False, 'LEGENDARY', 'YELLOW_BANDANA', 0, None, 100, 100, 1), ('SQUID', 1.2e6, False, 'RARE', None, 0, None, 61, 100, 0.2),
              ('BEE', 14e6, False, 'LEGENDARY', None, 0, None, 92, 100, 0.55), ('RABBIT', 3e5, False, 'UNCOMMON', None, 0, None, 47, 100, 0.1),
              ('MITHRIL_GOLEM', 7e6, False, 'EPIC', None, 0, None, 88, 100, 0.64), ('CHICKEN', 5e3, False, 'COMMON', None, 0, None, 12, 100, 0.8)]],
    jacob=dict(medals=dict(bronze=4, silver=11, gold=23), earnedMedals=dict(bronze=61, silver=88, gold=140, platinum=37, diamond=12), participations=352),
    pests=dict(beetle=312, cricket=288, fly=1204, locust=402, mite=188, mosquito=250, moth=214, rat=97, slug=140),
    garden=dict(experience=61210, gardenLevel=13, gardenProgress=0.36, completedVisitors=1842, uniqueVisitors=91, plots=['p%d' % i for i in range(17)],
                crops=dict(carrot='5210443', netherWart='7420981', sugarCane='3120774', melon='8420113', wheat='1840221'),
                cropMilestoneLevels=dict(carrot=34, netherWart=38, sugarCane=29, melon=37, wheat=22),
                cropUpgrades=dict(carrot=7, netherWart=9, sugarCane=5, melon=8, wheat=4), composter=dict(upgrades=dict(speed=18, multi_drop=14, fuel_cap=9, organic_matter_cap=11, cost_reduction=20))),
    skills={k: v[1] for k, v in LV.items()},
    memberData=dict(attributes=dict(mana_pool=42, dominance=31, lifeline=18, breeze=12, magic_find=9), garden=dict(copper=8421)),
    chocolateFactory=dict(chocolate=1_204_331_221, totalChocolate=98_221_440_112, chocolateSincePrestige=21_330_112_004, chocolateSpent=4_120_000_000, prestige=5,
                          uniqueRabbits=dict(common=182, uncommon=71, rare=60, epic=41, legendary=33, mythic=11, divine=4),
                          totalRabbits=dict(common=1204, uncommon=611, rare=402, epic=188, legendary=90, mythic=21, divine=5), unlockedZorro=True, refinedTrufflesConsumed=3),
    inventories=[dict(id=i, name=n, slotCount=c) for i, n, c in [('armor', 'Armor', 4), ('equipment', 'Equipment', 4), ('inventory', 'Inventory', 36),
                                                                 ('ender_chest', 'Ender Chest', 45), ('accessories', 'Accessory Bag', 45), ('backpack_1', 'Backpack 1', 54)]],
    minionSummary=dict(uniqueTiersCrafted=581, uniqueMinionTypes=58, maxedMinionTypes=21, currentSlots=24, maxSlots=26, nextSlotAtUniqueTiers=600, uniqueTiersToNextSlot=19),
    collectionSummary=dict(bosses={k: dict(id=k, name=n, amount=a, currentTier=t, maxTier=m, nextThreshold=x) for k, n, a, t, m, x in [
        ('catacombs_5', 'Livid', 412, 5, 7, 500), ('catacombs_6', 'Sadan', 233, 4, 7, 400), ('catacombs_7', 'Necron', 1204, 7, 7, 0)]}),
    stats=dict(
        dungeons=dict(catacombsExperience=212_440_110, catacombsLevel=44, catacombsProgress=0.61, selectedClass='mage', secretsFound=21412, classAverage=37.4,
                      classLevels={k: dict(level=l, xp=x, progress=p, xpCurrent=p * 1e6, xpForNext=1e6) for k, l, x, p in [
                          ('healer', 31, 9.1e6, .2), ('mage', 45, 260e6, .7), ('berserk', 38, 71e6, .4), ('archer', 40, 98e6, .9), ('tank', 33, 18e6, .1)]},
                      floors=floors([(0, 12, 55, 0, 201), (1, 40, 48, 71, 305), (5, 188, 122, 150, 312), (6, 141, 160, 201, 310), (7, 402, 244, 288, 317)]),
                      masterFloors=floors([(3, 61, 170, 202, 310), (5, 102, 161, 190, 312), (6, 133, 208, 239, 311), (7, 88, 351, 389, 308)])),
        slayer=dict(totalXp=6_412_000, bosses=dict(zombie=slayer(1_402_000, 9, 9, 0, [14, 22, 61, 180, 511]), spider=slayer(612_000, 8, 9, 1_000_000, [9, 11, 30, 902, 40]),
                                                   wolf=slayer(1_020_000, 9, 9, 0, [10, 20, 40, 1800]), enderman=slayer(2_880_000, 9, 9, 0, [4, 6, 101, 2100]),
                                                   blaze=slayer(498_000, 8, 9, 1_000_000, [3, 5, 40, 310]), vampire=slayer(940, 4, 5, 2400, [5, 11, 12, 6, 1]))),
        mining=dict(experience=812_000, hotmLevel=10, hotmProgress=1, peakOfTheMountainLevel=7, commissionMilestone=6, crystalNucleusRuns=214, selectedPickaxeAbility='pickaxe_toss',
                    powder=dict(mithril=dict(available=412_004, spent=9_800_221, total=10_212_225), gemstone=dict(available=1_204_551, spent=14_221_009, total=15_425_560),
                                glacite=dict(available=88_120, spent=4_120_334, total=4_208_454)),
                    crystals={k + '_crystal': dict(state=s, totalPlaced=n, totalFound=n + 2) for k, s, n in [('jade', 'FOUND', 214), ('amber', 'FOUND', 214), ('amethyst', 'NOT_FOUND', 213),
                              ('sapphire', 'FOUND', 214), ('topaz', 'NOT_FOUND', 213), ('jasper', 'FOUND', 12), ('ruby', 'NOT_FOUND', 9)]},
                    nodes=dict(mining_speed=50, mining_fortune=50, powder_buff=42, mole=151, great_explorer=20, lonesome_miner=30, efficient_miner=100, professional=88, daily_powder=1),
                    nodeToggles=dict(mole=True, professional=False), forgeProcesses=[dict(id='REFINED_DIAMOND', slot=1), dict(id='GEMSTONE_MIXTURE', slot=2)],
                    glacite=dict(fossilsDonatedCount=7, fossilDust=1210, corpsesLooted=dict(lapis=210, umber=88, tungsten=71, vanguard=9), mineshaftsEntered=402)),
        bestiary=dict(milestone=31.4, tiers=1204, maxTiers=2400, familyCount=214, familiesMaxed=48, totalKills=812_004, totalDeaths=1204,
                      categories=dict(island=dict(tiers=30, maxTiers=40, familyCount=6, familiesMaxed=2), the_end=dict(tiers=60, maxTiers=60, familyCount=5, familiesMaxed=5),
                                      crimson_isle=dict(tiers=88, maxTiers=180, familyCount=17, familiesMaxed=3), catacombs=dict(tiers=140, maxTiers=210, familyCount=20, familiesMaxed=8)),
                      families=dict(zealot=dict(kills=41200, deaths=12, tier=25, maxTier=25, nextTierKills=0), ghost=dict(kills=88120, deaths=140, tier=22, maxTier=25, nextTierKills=100_000),
                                    lord_jawbus=dict(kills=31, deaths=18, tier=6, maxTier=15, nextTierKills=50), thunder=dict(kills=74, deaths=3, tier=9, maxTier=15, nextTierKills=100),
                                    crypt_ghoul=dict(kills=31220, deaths=1, tier=14, maxTier=15, nextTierKills=40_000))),
        crimsonIsle=dict(selectedFaction='mages', magesReputation=9120, barbariansReputation=1204, kuudraCompletions=dict(none=12, hot=20, burning=31, fiery=60, infernal=212),
                         kuudraHighestWaves=dict(infernal=48), totalKuudraRuns=335, dojoPointsTotal=5210,
                         dojoTests=dict(mob_kb=dict(points=812, rank='A'), wall_jump=dict(points=1000, rank='S'), archer=dict(points=640, rank='B'), snake=dict(points=902, rank='A'))),
        fishing=dict(totalTrophyFishCaught=1912, trophyRank='gold', itemsFished=41220, treasuresCaught=812, largeTreasuresCaught=61, seaCreatureKills=9120, lavaSeaCreatureKills=3110,
                     trophyFishTierCounts=dict(bronze=1204, silver=512, gold=171, diamond=25),
                     trophyFishCounts={f'{n}_{t}': v for n, vs in dict(blobfish=(204, 81, 12, 2), gusher=(181, 70, 9, 1), lava_horse=(90, 31, 8, 0), vanille=(22, 6, 0, 0), golden_fish=(3, 1, 0, 0)).items()
                                       for t, v in zip(('bronze', 'silver', 'gold', 'diamond'), vs)}),
        rift=dict(motesPurse=137_242, lifetimeMotesEarned=2_410_221, enigmaSoulsFound=41, enigmaSoulsTotal=52, grubberStacks=4, visits=212, foundCats=['a', 'b', 'c', 'd', 'e', 'f'],
                  securedTrophies=[dict(type='wyldly_supreme', timestamp=1_752_000_000_000), dict(type='mirrored', timestamp=1_755_000_000_000)], unlockedEyes=['wyld_woods', 'west_village']),
        enchanting=dict(simon=dict(bestScores={'5': 14}), numbers=dict(bestScores={'5': 11}), pairings=dict(bestScores={'5': 212})),
        foraging=dict(hotfLevel=4, hotfExperience=41_000, hotfProgress=0.45, centerOfTheForestLevel=2, whispers=dict(forest=dict(available=212_004, total=392_004)),
                      nodes=dict(sweep=20, foraging_fortune=14), treeGifts=dict(fig=dict(milestoneTier=5, totalGifts=812), mangrove=dict(milestoneTier=3, totalGifts=204)), personalBests=dict(fig=3120)),
        accessories=dict(highestMagicalPower=1412, selectedPower='bloody', owned=['TARANTULA_RING', 'SPEED_ARTIFACT']),
        playerStats=dict(fairySouls=dict(collected=240, total=266), killsDeaths=dict(totalKills=911_204, totalDeaths=2210), damage=dict(highestCriticalDamage=412_220_110),
                         mythos=dict(killsMinosInquisitor=212, killsMinotaur=1204, killsGaiaConstruct=402), auctions=dict(bids=812, highestBid=1_040_000_000, won=402, goldSpent=21_000_000_000, created=1102, goldEarned=18_400_000_000),
                         derivations=dict(topKills=[dict(mobId='ghost', count=88120), dict(mobId='zealot', count=41200), dict(mobId='crypt_ghoul', count=31220)],
                                          topDeaths=[dict(mobId='fall', count=402), dict(mobId='void', count=310)])),
        miscStats=dict(essence=dict(wither=3912, dragon=880, undead=12044, crimson=6021), firstJoin=1_597_000_000_000, soulflow=41_220, highestPetScore=214, pelts=88),
        abiphone=dict(contactCount=31), harpQuest=dict(songs=dict(hymn_joy=dict(bestCompletion=1, perfectCompletions=2), frere_jacques=dict(bestCompletion=0.92, perfectCompletions=0))),
        skills=dict(totalXp=512e6, average=45.2, levels={k: level(k) for k in LV})))

account = dict(id='00000000-0000-4000-8000-0000000000aa', name='Exemplo', formattedName='Exemplo',
               profiles=[dict(profileId=member['profileId'], profileName='Mango', gameMode='classic', selected=True, deleted=False,
                              members=[dict(username='Exemplo', active=True), dict(username='Amigo', active=True)]),
                         dict(profileId='00000000-0000-4000-8000-000000000002', profileName='Kiwi', gameMode='ironman', selected=False, deleted=False, members=[dict(username='Exemplo', active=True)])],
               playerData=dict(newPackageRank='MVP_PLUS', monthlyPackageRank='NONE', rankPlusColor='LIGHT_PURPLE', guildMember=dict(guild=dict(name='Guilda de Exemplo', tag='EX'))))

L = '§6§lLEGENDARY '
bags = dict(
    armor={'0': item('WISE_WITHER_BOOTS', '§6Ancient Storm\'s Boots', 301, L + 'DUNGEON BOOTS'), '1': item('WISE_WITHER_LEGGINGS', '§6Ancient Storm\'s Leggings', 300, L + 'DUNGEON LEGGINGS'),
           '2': item('WISE_WITHER_CHESTPLATE', '§6Ancient Storm\'s Chestplate', 299, L + 'DUNGEON CHESTPLATE'), '3': item('DIAMOND_NECRON_HEAD', '§6Diamond Necron Head', 397, L + 'DUNGEON HELMET', damage=3)},
    equipment={'0': item('MOLTEN_NECKLACE', '§5Molten Necklace', 397, '§5§lEPIC NECKLACE', damage=3), '1': item('MOLTEN_CLOAK', '§5Molten Cloak', 397, '§5§lEPIC CLOAK', damage=3)},
    inventory={'0': item('HYPERION', '§dHeroic Hyperion §6✪✪✪✪✪', 267, '§d§lMYTHIC DUNGEON SWORD', ['§7Gear Score: §d1012', '§7Damage: §c+339.3', '§7Intelligence: §a+617.5']),
               '1': item('TERMINATOR', '§dSpiritual Terminator', 261, '§d§lMYTHIC BOW', ['§7Damage: §c+310']), '2': item('ASPECT_OF_THE_VOID', '§6Heroic Aspect of the Void', 277, L + 'SWORD'),
               '3': item('DIVAN_DRILL', '§dDivan\'s Drill', 409, '§d§lMYTHIC DRILL'), '8': item('SKYBLOCK_MENU', '§aSkyBlock Menu', 399, '§f§lCOMMON'),
               '9': item('ENCHANTED_DIAMOND', '§aEnchanted Diamond', 264, '§a§lUNCOMMON', count=64), '10': item('SUPERBOOM_TNT', '§9Superboom TNT', 46, '§9§lRARE', count=32),
               '11': item('ENDER_PEARL', '§fEnder Pearl', 368, '§f§lCOMMON', count=16), '20': item('SPIRIT_LEAP', '§9Spirit Leap', 397, '§9§lRARE', count=8, damage=3)},
    ender_chest={str(i): item('ENCHANTED_GOLD', '§aEnchanted Gold', 266, '§a§lUNCOMMON', count=64) for i in range(0, 20, 3)},
    accessories={'0': item('TARANTULA_RING', '§6Tarantula Ring', 397, L + 'ACCESSORY', damage=3), '1': item('SPEED_ARTIFACT', '§9Speed Artifact', 397, '§9§lRARE ACCESSORY', damage=3)},
    backpack_1={'4': item('NECRON_HANDLE', '§5Necron\'s Handle', 280, '§5§lEPIC')})
names = {i['id']: i for i in member['inventories']}
out = dict(account=account, member=member, bags={k: dict(names[k], items=v) for k, v in bags.items()})
json.dump(out, open(sys.argv[1], 'w', encoding='utf8', newline='\n'), ensure_ascii=False, separators=(',', ':'))
