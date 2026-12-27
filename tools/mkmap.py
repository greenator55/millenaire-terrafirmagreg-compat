# writes the SRG->readable mapping (TSRG) used by Forge's renaming tool
import re
src=open('tools/remap.py',encoding='utf8').read().split("if __name__")[0]
exec(src)
out=[];cur=None;n=0
n2=dict((b,a) for a,b in o2n.items())
def cl(c): return n2.get(c.replace('/','.'),c.replace('/','.')).replace('.','/')
def dd(x): return re.sub(r'L([^;]+);',lambda m:'L'+cl(m[1])+';',x)
for l in open(srg,encoding='utf8'):
    if l.startswith(('tsrg2','\t\t')): continue
    if l[0]!='\t':
        cur=l.split(' ')[0]; nm=l.split(' ')[1].strip(); out.append(f'{nm} {nm}'); continue
    p=l.split(); s=p[-1]
    if s[:2] not in('m_','f_'): continue
    k=(cur,p[0],p[1] if len(p)==3 else None)
    # off_m keys use readable descriptors
    nmm=off_m.get(k)
    if nmm is None: continue
    out.append('\t'+s+' '+dd(p[1])+' '+nmm if len(p)==3 else '\t'+s+' '+nmm); n+=1
open('tools/srg2named.tsrg','w',encoding='utf8',newline='\n').write('\n'.join(out)+'\n'); print(len(out),n)
