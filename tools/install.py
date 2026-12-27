"""Installs the add-on into a TerraFirmaGreg copy and removes the older patch, leaving TerraFirmaGreg's own files as downloaded.
usage: install.py <instance> <untouched instance> [--apply]   (without --apply it only lists what it would do)"""
import os,sys,shutil,filecmp
I,P=sys.argv[1:3]; go='--apply' in sys.argv; D=os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),'dist')
def do(msg,f):
    print(('DONE ' if go else 'WOULD ')+msg)
    if go: f()
n=lambda p: open(p,'rb').read().replace(b'\r\n',b'\n').strip()
r='config/reliable_remover/minecraft.json'
if n(f'{I}/{r}')!=n(f'{P}/{r}'): do('restore '+r,lambda: shutil.copy2(f'{P}/{r}',f'{I}/{r}'))
if os.path.exists(f'{I}/{r}.original'): do('remove '+r+'.original (the old patch\'s backup)',lambda: os.remove(f'{I}/{r}.original'))
for f in ('kubejs/server_scripts/millenaire_compat.js','kubejs/startup_scripts/millenaire_food.js'):
    if os.path.exists(f'{I}/{f}'): do('remove '+f,lambda f=f: os.remove(f'{I}/{f}'))
for f in ('mods/tfc-villages.jar','mods/millenaire-9.1.1+mc1.20.1.jar','defaultconfigs/millenaire-server.toml'):
    if not os.path.exists(f'{I}/{f}') or not filecmp.cmp(f'{I}/{f}',f'{D}/{f}',False): do('install '+f,lambda f=f: shutil.copy2(f'{D}/{f}',f'{I}/{f}'))
c=f'{I}/millenaire-custom/tfg-compat'
if os.path.isdir(c): do('remove millenaire-custom/tfg-compat (the add-on now carries it inside its jar)',lambda: shutil.rmtree(c))
if go:
    bad=[]
    for s in ('kubejs','config/reliable_remover','datapacks','mods'):
        a={os.path.relpath(os.path.join(d,f),P) for d,_,fs in os.walk(f'{P}/{s}') for f in fs}; b={os.path.relpath(os.path.join(d,f),I) for d,_,fs in os.walk(f'{I}/{s}') for f in fs}
        bad+=[x for x in a-b]+[x for x in b-a if 'illenaire' not in x and 'tfc-villages' not in x]+[x for x in a&b if (s!='mods' and n(f'{P}/{x}')!=n(f'{I}/{x}')) or os.path.getsize(f'{P}/{x}')!=os.path.getsize(f'{I}/{x}') and s=='mods']
    print('CHECK: TerraFirmaGreg files that differ from the untouched copy:',bad or 'none')
