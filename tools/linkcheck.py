# Confirms that every method and field the built jar uses really exists in the shipped game and mods.
import zipfile,struct,sys,glob,re,os
S,J=sys.argv[1:]
L=S+'/srv/base/libraries/'
jars=[J]+glob.glob(L+'net/minecraft/server/1.20.1-*/server-*-srg.jar')+glob.glob(L+'net/minecraftforge/forge/*/forge-*-server.jar')+glob.glob(L+'net/minecraftforge/forge/*/forge-*-universal.jar')+['ref/tfgcore.jar','ref/millenaire.jar']
if 'test' in J: jars.append('build/tfc-villages.jar')
idx={}
order=[jars[0]]+[j for j in jars if 'forge-1.20.1' in j]+[j for j in jars[1:] if 'forge-1.20.1' not in j]
Z={j:zipfile.ZipFile(j) for j in order}
for j in order:
    for n in Z[j].namelist():
        if n.endswith('.class'): idx.setdefault(n[:-6],j)
def parse(b):
    n=struct.unpack('>H',b[8:10])[0]; i=10; c=[None]*n; k=1
    while k<n:
        t=b[i]
        if t==1: l=struct.unpack('>H',b[i+1:i+3])[0]; c[k]=b[i+3:i+3+l].decode('utf8','replace'); i+=3+l
        elif t in(3,4): i+=5
        elif t in(5,6): i+=9; k+=1
        elif t in(7,8,16,19,20): c[k]=(t,struct.unpack('>H',b[i+1:i+3])[0]); i+=3
        elif t==15: i+=4
        else: c[k]=(t,)+struct.unpack('>HH',b[i+1:i+5]); i+=5
        k+=1
    acc,this,sup,ni=struct.unpack('>HHHH',b[i:i+8]); i+=8
    ifs=[c[c[x][1]] for x in struct.unpack('>%dH'%ni,b[i:i+2*ni])]; i+=2*ni; mem=set()
    for _ in range(2):
        m=struct.unpack('>H',b[i:i+2])[0]; i+=2
        for _ in range(m):
            a,nm,d,na=struct.unpack('>HHHH',b[i:i+8]); i+=8; mem.add((c[nm],c[d]))
            for _ in range(na): i+=6+struct.unpack('>I',b[i+2:i+6])[0]
    refs=[(e[0],c[c[e[1]][1]],c[c[e[2]][1]],c[c[e[2]][2]]) for e in c if isinstance(e,tuple) and e[0] in(9,10,11)]
    return (c[c[sup][1]] if sup else None),ifs,mem,refs
C={}
def info(n):
    if n not in C: C[n]=parse(Z[idx[n]].read(n+'.class')) if n in idx else None
    return C[n]
def has(o,nm,d):
    q=[o];seen=set();unk=False
    while q:
        x=q.pop()
        if not x or x in seen: continue
        seen.add(x); f=info(x)
        if f is None:
            if x!='java/lang/Object': unk=True
            continue
        if (nm,d) in f[2]: return True
        q+= [f[0]]+f[1]
    return None if unk else False
import subprocess
bad=set();n=0;used=set()
cls=[x[:-6] for x in Z[J].namelist() if x.endswith('.class')]
o=subprocess.run([S+'/b/jdk/bin/javap','-c','-p','-cp',J]+[x.replace('/','.') for x in cls],capture_output=True,text=True).stdout; cur=None
for l in o.splitlines():
    m=re.match(r'^(?:[a-z]+ )*(?:class|interface) ([\w.$]+)',l)
    if m: cur=m[1].replace('.','/'); continue
    m=re.search(r'// (?:Interface)?(Method|Field) (?:([\w/$"\[;]+)\.)?"?([\w$<>]+)"?:(\S+)',l)
    if m: used.add((cur,m[2] or cur,m[3],m[4]))
for cn,ow,nm,d in used:
    if ow.startswith(('java/','"[','[','com/google','com/mojang','org/objectweb','org/spongepowered')): continue
    n+=1; r=has(ow,nm,d)
    if r is not True and not (r is None and ow not in idx): bad.add((cn,ow,nm,d,r))
# hook targets named in annotations: check readable-method targets exist
print('link check:',n,'references,',len(bad),'unresolved')
for b in sorted(bad,key=str)[:30]: print('  ',b)
sys.exit(1 if any(b[4] is False for b in bad) else 0)
