"""Writes the cottage jobs: what a household villager gathers or makes when a building project lacks something nobody there produces."""
import json,os,glob
OUT='src/resources/tfcvillages/gathering'
for f in glob.glob(OUT+'/cottage_*.json'): os.remove(f)
W='tfc:wood/log/'; B='tfc:rock/bricks/limestone'
# name: (output, count, logs burnt, ticks per piece, label)
J={'stone':(B,4,0,240,'forage'),'spruce':(W+'spruce',2,0,240,'forage'),'oak':(W+'oak',2,0,240,'forage'),'blackwood':(W+'blackwood',2,0,240,'forage'),'kapok':(W+'kapok',2,0,240,'forage'),
 'gravel':('tfc:rock/gravel/limestone',4,0,200,'forage'),'wool':('minecraft:white_wool',1,0,300,'forage'),'hay':('minecraft:hay_block',1,0,240,'forage'),'sandstone':('tfc:raw_sandstone/yellow',2,0,240,'forage'),'bone':('minecraft:bone_block',1,0,300,'forage'),
 'iron':('minecraft:iron_ingot',1,4,400,'smelt'),'gold':('minecraft:gold_ingot',1,4,600,'smelt'),'cauldron':('minecraft:cauldron',1,8,600,'smelt'),
 'glass':('minecraft:glass',2,1,300,'smelt'),'bookshelf':('tfc:wood/planks/oak_bookshelf',1,2,400,'craft'),'banner':('minecraft:white_banner',1,1,400,'craft'),
 'timberplain':('millenaire:timber_frame_plain',4,1,240,'craft'),'timbercross':('millenaire:timber_frame_cross',4,1,240,'craft'),'tapestry':('millenaire:wall_tapestry',1,0,600,'craft'),'rosette':('millenaire:rosette',1,1,600,'craft'),
 'hidehanging':('millenaire:wall_hide_hanging',1,0,600,'craft'),'carving':('millenaire:inuit_carving',1,0,600,'craft'),'mayanstatue':('millenaire:wall_mayan_statue',1,0,600,'craft'),
 'iconmedium':('millenaire:wall_byzantine_icon_medium',1,0,900,'craft'),'iconlarge':('millenaire:wall_byzantine_icon_large',1,0,1200,'craft'),
 'redstone':('millenaire:red_sandstone_carved',2,0,400,'craft'),'ochrestone':('millenaire:ochre_sandstone_carved',2,0,400,'craft'),'mayangold':('millenaire:mayan_gold_block',1,4,600,'smelt'),
 'whitebrick':('millenaire:decorated_brick_white',2,1,400,'craft')}
for c in('white','red','yellow','blue','purple','light_blue'): J[c+'carpet']=(f'minecraft:{c}_carpet',2,0,400,'craft')
for c in('white','yellow','yellow_red','green_blue','red_blue'): J['stained_'+c]=(f'millenaire:stained_glass_{c}',2,1,400,'smelt')
for s in('large','medium','small'): J['wallcarpet_'+s]=(f'millenaire:wall_carpet_{s}',1,0,600,'craft')
for s in('decorated','ornamented'): J['mudbrick_'+s]=(f'millenaire:mud_brick_seljuk_{s}',2,0,300,'craft')
J['mudbrick_smooth']=('millenaire:mud_brick_smooth',2,0,300,'craft')
WHO={'byzantines':('wife_byzantine','cauldron purplecarpet yellowcarpet iconmedium iconlarge'),
 'indian':('peasantwife','stone iron hay kapok bluecarpet redcarpet banner sandstone whitebrick wool ochrestone redstone'),
 'inuits':('inuit_wife','stone banner hidehanging carving bone cauldron'),
 'japanese':('peasantwife','stone iron gold wool bookshelf gravel'),
 'mayan':('peasantwife','stone mayanstatue wool mayangold'),
 'norman':('wife','stone iron gold bookshelf redcarpet yellowcarpet whitecarpet bluecarpet banner timberplain timbercross stained_white stained_yellow stained_yellow_red stained_green_blue stained_red_blue rosette tapestry cauldron blackwood oak spruce wool glass'),
 'seljuk':('turk_peasantwife','spruce stone iron hay wallcarpet_large wallcarpet_medium wallcarpet_small whitecarpet light_bluecarpet gold mudbrick_decorated mudbrick_ornamented mudbrick_smooth wool banner')}
used={j for _,(v,js) in WHO.items() for j in js.split()}
for n in sorted(used):
    o,c,logs,t,label=J[n]
    d={'handler':'crafting','priority':60,'priorityRandom':30,'scanRadius':32,'batchRadius':8,'maxActionsPerTask':5,'actionCooldown':t,'stuckTimeout':4000,'walkSpeed':0.6,
       'maxSimultaneousTotal':2,'minimumHour':-1,'maximumHour':12500,
       'handlerParams':dict(([('inputs',[{'item':'#tfcvillages:fuel','count':logs}])] if logs else [])+[('outputs',[{'item':o,'count':c}])]),
       'heldItems':[o],'labelKey':'cottage_'+label}
    json.dump(d,open(f'{OUT}/cottage_{n}.json','w'),indent=2)
TH={'byzantines':['thorthodoxo','themporikos','thstratiotike'],'indian':['townhall'],'inuits':['inuittownhall'],'japanese':['japanesetownhall'],'mayan':['mayantownhall'],'norman':['townhall'],'seljuk':['townhall']}
r={}
for c,(v,js) in WHO.items():
    r[c]={'villager':v,'goals':['millenaire:cottage_'+j for j in js.split()],'town_halls':TH[c],'deliver':[J[j][0] for j in js.split()]}
# villagers who collect these and, in Millenaire's own data, never put them down anywhere (found by tools/pockets.py)
HOME={'indian':{'adivasipeasant':['minecraft:feather','minecraft:egg'],'peasantwife':['minecraft:feather','minecraft:egg']},'inuits':{'inuit_lonefisherman':['tfc:food/cod']},
 'japanese':{'loneminer':['tfc:rock/gravel/limestone'],'peasant':['minecraft:feather','minecraft:egg'],'peasantwife':['millenaire:ikayaki','minecraft:ink_sac']},
 'norman':{'herbalist':['minecraft:light_blue_dye','minecraft:yellow_dye']},
 'seljuk':{'turk_headfarmer':['millenaire:olives'],'turk_peasant':['millenaire:mud_brick','tfc:food/wheat'],'turk_richwoman':['minecraft:yellow_dye','minecraft:light_blue_dye','minecraft:red_dye'],
  'turk_shepherd':['minecraft:bone'],'turk_stonecrafter':['millenaire:mud_brick'],'turk_richpeasantwife':['millenaire:cotton']}}
for c in r: r[c]['bring_home']=HOME.get(c,{})
json.dump(r,open('src/resources/tfcvillages/cottage.json','w'),indent=1)
os.makedirs('src/resources/assets/tfcvillages/lang',exist_ok=True)
L={}
for k,(now,off) in {'forage':('Foraging for building materials','Off to forage'),'smelt':('Smelting what the village lacks','Off to smelt'),'craft':('Making what the village lacks','Off to work')}.items():
    L[f'goal.millenaire.cottage_{k}']=now; L[f'goal.millenaire.cottage_{k}.travelling']=off
for n in used:
    k={'forage':'Foraging for building materials','smelt':'Smelting what the village lacks','craft':'Making what the village lacks'}[J[n][4]]
    L[f'goal.millenaire.cottage_{n}']=k; L[f'goal.millenaire.cottage_{n}.travelling']=k
json.dump(L,open('src/resources/assets/tfcvillages/lang/en_us.json','w'),indent=1)
print(len(used),'cottage jobs')
json.dump(sorted(os.path.basename(f)[:-5] for f in glob.glob(OUT+'/*.json')),open('src/resources/tfcvillages/jobs.json','w'),indent=1)
