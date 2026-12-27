import re,sys,zipfile,os,shutil
S=sys.argv[1]; L=open(S+'/srv/run/console.log',encoding='utf8',errors='replace').read()
bad=set(x.strip() for x in re.findall(r'^\s*(.+?) (?:\([^)]*\) )?has (?:class loading errors|failed to load correctly)',L,re.M)); moved=[]
for f in os.listdir(S+'/srv/run/mods'):
    p=S+'/srv/run/mods/'+f
    try:
        z=zipfile.ZipFile(p); t=z.read('META-INF/mods.toml').decode('utf8','replace'); z.close()
    except Exception: continue
    n=set(re.findall(r'displayName\s*=\s*["\']+([^"\']+)',t))
    if n&bad and not f.startswith(('millenaire','tfc-villages')): shutil.move(p,S+'/srv/clientonly/'+f); moved.append(f)
print(len(bad),'moved',moved,'unmatched',[b for b in bad if len(b)<60][:20] if not moved else '')
