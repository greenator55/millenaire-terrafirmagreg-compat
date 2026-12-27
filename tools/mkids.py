import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
# Builds the vanilla -> TFC table and checks it against the untouched pack.
import json,glob,zipfile,re,os,sys
I=PACK
inv=json.load(open('ref/inventory.json')); D=set()
def w(x):
    if isinstance(x,str): D.add(x)
    elif isinstance(x,list): [w(i) for i in x]
    elif isinstance(x,dict): [w(i) for i in x.values()]
for f in glob.glob(I+'/config/reliable_remover/*.json'): w(json.load(open(f,encoding='utf8')))
items=set();blocks=set()
if os.path.exists('ref/ids.json'): j=json.load(open('ref/ids.json')); items=set(j['i']);blocks=set(j['b'])
else:
    def scan(z):
        for n in z:
            m=re.match(r'assets/([^/]+)/(models/item|blockstates)/(.+)\.json$',n)
            if m: (items if m[2]=='models/item' else blocks).add(m[1]+':'+m[3])
    for p in glob.glob(I+'/mods/*.jar')+[INSTALL+'/versions/1.20.1/1.20.1.jar','ref/millenaire.jar']:
        try: scan(zipfile.ZipFile(p).namelist())
        except Exception as e: print('skip',p,e)
    for r,_,fs in os.walk(I+'/kubejs/assets'): scan([(r+'/'+f).replace('\\','/').split('kubejs/')[1] for f in fs])
    json.dump({'i':sorted(items),'b':sorted(blocks)},open('ref/ids.json','w'))
W={'oak':'oak','spruce':'spruce','birch':'birch','jungle':'kapok','acacia':'acacia','dark_oak':'blackwood'}
it={};bl={}
for v,t in W.items():
    for s in ('planks','fence','fence_gate','door','trapdoor','slab','stairs','sign','button','pressure_plate'):
        n='tfc:wood/planks/'+t+('' if s=='planks' else '_'+s); it[f'{v}_{s}']=n; bl[f'{v}_{s}']=n
    bl[f'{v}_wall_sign']=f'tfc:wood/planks/{t}_wall_sign'
    for s,q in (('log','log'),('wood','wood'),('sapling','sapling'),('leaves','leaves')): it[f'{v}_{s}']=bl[f'{v}_{s}']=f'tfc:wood/{q}/{t}'
    for s in ('log','wood'): it[f'stripped_{v}_{s}']=bl[f'stripped_{v}_{s}']=f'tfc:wood/stripped_{s}/{t}'
R='limestone'   # dressed stone; DK is the darker stone used where Millenaire uses cobble
DK='andesite'
def fam(src,dst,shapes=('stairs','slab','wall')):
    for m in (it,bl):
        m[src]=dst
        b=src[:-1] if src.endswith('bricks') else src
        for s in shapes: m[f'{b}_{s}']=f'{dst}_{s}'
fam('stone_bricks',f'tfc:rock/bricks/{R}'); fam('mossy_stone_bricks',f'tfc:rock/mossy_bricks/{R}'); fam('stone',f'tfc:rock/bricks/{R}',('stairs','slab'))
fam('cobblestone',f'tfc:rock/bricks/{DK}'); fam('mossy_cobblestone',f'tfc:rock/mossy_bricks/{DK}')
it['cobblestone']=f'tfc:rock/cobble/{R}'; it['mossy_cobblestone']=f'tfc:rock/mossy_cobble/{R}'; it['stone']=f'tfc:rock/bricks/{R}'
for m in (it,bl):
    m['chiseled_stone_bricks']=f'tfc:rock/chiseled/{R}'; m['cracked_stone_bricks']=f'tfc:rock/bricks/{R}'
    for r in ('granite','diorite','andesite'): m[r]=f'tfc:rock/bricks/{r}'; m['polished_'+r]=f'tfc:rock/bricks/{r}'
    m['stone_button']=f'tfc:rock/button/{R}'; m['stone_pressure_plate']=f'tfc:rock/pressure_plate/{R}'
    for v,t in (('sandstone','raw_sandstone'),('smooth_sandstone','smooth_sandstone'),('cut_sandstone','cut_sandstone')):
        m[v]=f'tfc:{t}/yellow'
        for s in ('stairs','slab','wall'): m[f'{v}_{s}']=f'tfc:{t}/yellow_{s}'
    m['pumpkin']='tfc:pumpkin'; m['melon']='tfc:melon'; m['bookshelf']='tfc:wood/planks/oak_bookshelf'; m['crafting_table']='tfc:wood/planks/oak_workbench'
    m['cactus']='tfc:plant/barrel_cactus'
    for f,t in (('poppy','poppy'),('dandelion','dandelion'),('blue_orchid','blue_orchid'),('allium','allium'),('oxeye_daisy','oxeye_daisy'),('red_tulip','tulip_red'),('orange_tulip','tulip_orange'),('white_tulip','tulip_white'),('pink_tulip','tulip_pink'),('azure_bluet','houstonia'),('cornflower','grape_hyacinth'),('rose_bush','rose'),('vine','ivy'),('sunflower','black_eyed_susan')): m[f]='tfc:plant/'+t
    m['iron_bars']='tfc:metal/bars/wrought_iron'; m['chest']='tfc:wood/chest/oak'; m['anvil']='tfc:rock/anvil/andesite'
bl.update({'grass':'tfc:plant/bluegrass','short_grass':'tfc:plant/bluegrass','tall_grass':'tfc:plant/ryegrass','fern':'tfc:plant/lady_fern','large_fern':'tfc:plant/ostrich_fern','dead_bush':'tfc:plant/dead_bush','wheat':'tfc:crop/wheat','carrots':'tfc:crop/carrot','potatoes':'tfc:crop/potato','sea_lantern':'minecraft:glowstone','farmland':'tfc:farmland/loam',
 'iron_ore':'tfc:rock/bricks/'+R,'redstone_ore':'tfc:rock/bricks/'+R,'diamond_ore':'tfc:rock/bricks/'+R,'gold_ore':'tfc:rock/bricks/'+R,'coal_ore':'tfc:rock/bricks/'+R,'lapis_ore':'tfc:rock/bricks/'+R,'cake':'minecraft:air','nether_wart':'minecraft:air'})
it.update({'dirt':'tfc:dirt/loam','coarse_dirt':'tfg:coarse_dirt/loam','sand':'tfc:sand/yellow','gravel':'tfc:rock/gravel/'+R,'farmland':'tfc:farmland/loam',
 'wheat':'tfc:food/wheat','wheat_seeds':'tfc:seeds/wheat','bread':'tfc:food/wheat_bread','carrot':'tfc:food/carrot','potato':'tfc:food/potato','baked_potato':'tfc:food/baked_potato',
 'beef':'tfc:food/beef','cooked_beef':'tfc:food/cooked_beef','porkchop':'tfc:food/pork','cooked_porkchop':'tfc:food/cooked_pork','mutton':'tfc:food/mutton','cooked_mutton':'tfc:food/cooked_mutton','chicken':'tfc:food/chicken','cooked_chicken':'tfc:food/cooked_chicken','rabbit':'tfc:food/rabbit','cooked_rabbit':'tfc:food/cooked_rabbit','cod':'tfc:food/cod','cooked_cod':'tfc:food/cooked_cod',
 'apple':'tfc:food/red_apple','sugar_cane':'tfc:food/sugarcane','cocoa_beans':'firmalife:food/cocoa_beans','glass_bottle':'tfc:silica_glass_bottle','pumpkin_seeds':'tfc:seeds/pumpkin','melon_seeds':'tfc:seeds/melon','coal':'minecraft:charcoal','cake':'tfc:cake','rabbit_hide':'tfc:small_raw_hide','barrel':'tfc:wood/barrel/oak','compass':'minecraft:map','cookie':'firmalife:food/chocolate_chip_cookie',
 'wooden_sword':'tfc:stone/knife/sedimentary','stone_sword':'tfc:stone/knife/sedimentary','fishing_rod':'tfc:metal/fishing_rod/copper','shears':'tfc:metal/shears/wrought_iron','raw_iron':'tfc:ore/normal_hematite','raw_gold':'tfc:ore/normal_native_gold','brown_mushroom':'minecraft:brown_mushroom','red_mushroom':'minecraft:red_mushroom'})
MET=('wooden','stone','iron','diamond','golden','chainmail')
for m in MET:
    for x in ('axe','hoe','shovel','pickaxe','sword'): it[f'{m}_{x}']=f'millenaire:norman_{x}'
    for x in ('helmet','chestplate','leggings','boots'): it[f'{m}_{x}']=f'millenaire:norman_{x}'
it['sunflower']=bl['sunflower']='tfc:plant/dandelion'
# no TFC counterpart: entries using these are left out
for o in ('iron','redstone','diamond','gold','coal','lapis'): it[o+'_ore']='tfc:rock/bricks/'+R
it['sea_lantern']='minecraft:glowstone'  # '_ore']
bl['sugar_cane']='tfc:crop/sugarcane'
for r in ('granite','diorite','andesite'): it[r]='tfc:rock/raw/diorite'; it['polished_'+r]='tfc:rock/smooth/diorite'
# what a building pays when the block it gets differs from the block Millenaire priced
for r in ('granite','diorite','andesite'): bl['polished_'+r]='tfc:rock/smooth/diorite'
PAY={'minecraft:diorite':'tfc:rock/bricks/limestone','minecraft:granite':'tfc:rock/bricks/limestone','minecraft:andesite':'tfc:rock/bricks/limestone','minecraft:cobblestone':'tfc:rock/bricks/limestone','minecraft:mossy_cobblestone':'tfc:rock/bricks/limestone','minecraft:mossy_stone_bricks':'tfc:rock/bricks/limestone'}
# Millenaire's food settings misspell four of its own foods, which therefore did nothing
FIXED={'millenaire:inuit_bear_stew':'millenaire:inuitbearstew','millenaire:inuit_meaty_stew':'millenaire:inuitmeatystew','millenaire:inuit_potato_stew':'millenaire:inuitpotatostew','millenaire:olive_oil':'millenaire:oliveoil'}
DROP=['brown_mushroom','red_mushroom','nether_wart','ghast_tear','totem_of_undying']
for d in DROP: it.pop(d,None)
it={'minecraft:'+k:v for k,v in it.items() if v!='minecraft:'+k}; bl={'minecraft:'+k:v for k,v in bl.items() if v!='minecraft:'+k}
if __name__=='__main__':
    bad=[(k,v) for k,v in it.items() if v not in items and v!='minecraft:air' or v in D]; badb=[(k,v) for k,v in bl.items() if v not in blocks and v!='minecraft:air' or v in D]
    used=set(k for k in inv['items']); ub=set(inv['blocks'])
    print('items',len(it),'blocks',len(bl)); print('BAD items used',[(k,v,'DELETED' if v in D else 'missing') for k,v in bad if k in used]); print('BAD blocks used',[(k,v,'DELETED' if v in D else 'missing') for k,v in badb if k in ub])
    print('unmapped deleted items',sorted(k for k in used if k in D and k not in it)); print('unmapped deleted blocks',sorted(k for k in ub if k in D and k not in bl))
    b2=set(k for k,_ in bad); b3=set(k for k,_ in badb)
    json.dump({'items':dict({k:v for k,v in sorted(it.items()) if k not in b2},**FIXED),'blocks':{k:v for k,v in sorted(bl.items()) if k not in b3},'drop':['minecraft:'+d for d in DROP],'pay':PAY,'entities':{'minecraft:'+a:'tfc:'+a for a in ('cow','pig','sheep','chicken','rabbit','squid')}},open('src/resources/tfcvillages/map.json','w',newline='\n'),indent=1)
