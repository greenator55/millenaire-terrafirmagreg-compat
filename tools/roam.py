# walks through new land with a real player's surroundings loaded and records every village that appears by itself
# roam.py <x0> <z0> <columns> <rows> <seconds per step>
import sys,time,re; sys.path.insert(0,'tools'); import rcon
X,Z,C,R,W=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]),int(sys.argv[4]),float(sys.argv[5]); L=open('ref/roam.log','a',encoding='utf8')
def q(c):
    for i in range(3):
        try: return rcon.run([c],timeout=100)[0].strip()
        except Exception as e: r='ERR '+str(e); time.sleep(2)
    return r
def area(op,x,z): q(f'forceload {op} {x-136} {z-136} {x+135} {z}'); q(f'forceload {op} {x-136} {z+1} {x+135} {z+135}')
n=0; t0=time.time(); held=[]
for j in range(R):
    for i in (range(C) if j%2==0 else range(C-1,-1,-1)):
        x,z=X+i*208,Z+j*208; q(f'millenaire test move {x} 150 {z}'); area('add',x,z); held.append((x,z)); time.sleep(W)
        if len(held)>3: area('remove',*held.pop(0)); area('add',x,z)
        v=q('millenaire villages'); m=re.search(r'(\d+) village',v); k=int(m[1]) if m else 0
        print(round(time.time()-t0),'step',i,j,'villages',k,v if k!=n else '',file=L,flush=True); n=k
print('END',round(time.time()-t0),'villages',n,file=L,flush=True)
