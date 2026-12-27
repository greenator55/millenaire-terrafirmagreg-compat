import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
# starts the scratch game client offline, straight into a singleplayer world
import json,os,sys,subprocess,re
S,world=sys.argv[1:3]; I=INSTALL; G=S+'/cli'
f=json.load(open(I+'/versions/forge-47.4.13/forge-47.4.13.json')); v=json.load(open(I+'/versions/1.20.1/1.20.1.json'))
def ok(l):
    r=l.get('rules'); 
    if not r: return True
    a=False
    for x in r:
        if 'os' not in x or x['os'].get('name')=='windows': a=x['action']=='allow'
    return a
cp=[];seen=set()
for l in f['libraries']+v['libraries']:
    if not ok(l) or 'natives-windows-' in l['name']: continue
    p=l.get('downloads',{}).get('artifact',{}).get('path')
    if not p: g,a,ver=l['name'].split(':')[:3]; p=g.replace('.','/')+f'/{a}/{ver}/{a}-{ver}.jar'
    k=':'.join(l['name'].split(':')[:2]+l['name'].split(':')[3:])
    if k in seen: continue
    seen.add(k); q=I+'/libraries/'+p
    if os.path.exists(q): cp.append(q)
    else: print('missing',q)
cp.append(I+'/versions/forge-47.4.13/forge-47.4.13.jar' if os.path.exists(I+'/versions/forge-47.4.13/forge-47.4.13.jar') else I+'/versions/1.20.1/1.20.1.jar')
sub={'${version_name}':'forge-47.4.13','${library_directory}':I+'/libraries','${classpath_separator}':';'}
def s(x):
    for a,b in sub.items(): x=x.replace(a,b)
    return x
nat=I+'/natives/forge-47.4.13'
j=[I+'/java/java-runtime-gamma/bin/java.exe','-Xmx8g','-Xms2g','-XX:+UseG1GC','-Djava.library.path='+nat]+[s(x) for x in f['arguments']['jvm']]+['-cp',';'.join(cp),f['mainClass']]
g=['--username','Tester','--version','forge-47.4.13','--gameDir',G,'--assetsDir',I+'/assets','--assetIndex',v['assetIndex']['id'],'--uuid','00000000000000000000000000000001','--accessToken','0','--userType','legacy','--versionType','test','--width','1280','--height','720','--quickPlaySingleplayer',world]+f['arguments']['game']
os.chdir(G); sys.exit(subprocess.call(j+g,stdout=open('console.log','w'),stderr=subprocess.STDOUT))
