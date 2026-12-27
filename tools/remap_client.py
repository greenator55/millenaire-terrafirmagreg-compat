import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
# SRG -> readable names, applied to a decompiled source tree
import re,sys,glob,os
L='server/base/libraries/'
srg=L+'de/oceanlabs/mcp/mcp_config/1.20.1-20230612.114412/mcp_config-1.20.1-20230612.114412-mappings-merged.txt'
off=INSTALL+'/libraries/net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-mappings.txt'
o2n={}
for l in open(off,encoding='utf8'):
    if l[0] not in ' #': a,b=l.rstrip()[:-1].split(' -> '); o2n[a]=b
P={'void':'V','int':'I','boolean':'Z','float':'F','double':'D','long':'J','byte':'B','short':'S','char':'C'}
def d(t):
    n=t.count('[]'); t=t.replace('[]',''); return '['*n+(P.get(t) or 'L'+o2n.get(t,t).replace('.','/')+';')
off_m={};cur=None
for l in open(off,encoding='utf8'):
    if l[0]=='#': continue
    if l[0]!=' ': cur=l.rstrip()[:-1].split(' -> ')[1].replace('.','/'); continue
    a,b=l.strip().split(' -> '); a=re.sub(r'^\d+:\d+:','',a); t,n=a.split(' ',1)
    if '(' in n:
        nm,ar=n[:-1].split('('); off_m[(cur,b,'('+''.join(d(x) for x in ar.split(',') if x)+')'+d(t))]=nm
    else: off_m[(cur,b,None)]=n
mp={};cur=None
for l in open(srg,encoding='utf8'):
    if l.startswith('\t\t') : continue
    if l[0]!='\t': cur=l.split(' ')[0]; continue
    p=l.split()
    k=(cur,p[0],p[1] if len(p)==3 else None); s=p[-1]
    if s[:2] in('m_','f_') and k in off_m: mp[s]=off_m[k]
print('names',len(mp))
if __name__=='__main__' and len(sys.argv)>1:
    r=re.compile(r'\b[mf]_\d+_\b'); n=0
    for f in glob.glob(sys.argv[1]+'/**/*.java',recursive=True):
        t=open(f,encoding='utf8').read(); u=r.sub(lambda m:mp.get(m[0],m[0]),t)
        if u!=t: open(f,'w',encoding='utf8',newline='\n').write(u); n+=1
    print('files',n)
