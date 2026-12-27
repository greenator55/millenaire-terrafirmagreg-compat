# day-by-day run: <days> <seconds per day>; logs herds, stock, fields and damage
import sys,time,re; sys.path.insert(0,'tools'); import rcon
D,Sx=int(sys.argv[1]),float(sys.argv[2]); L=open('ref/longrun.log','a',encoding='utf8')
def q(c):
    try: return rcon.run([c],timeout=100)[0]
    except Exception as e: return 'ERR '+str(e)
def w(*a): print(*a,file=L,flush=True)
w('=== start',time.ctime(),q('tfcv snap'))
for d in range(D):
    if len(sys.argv)>3: q('tfcv feed')
    m=re.search(r'(\d+)',q('time query daytime')); dt=int(m[1])%24000 if m else 0
    q('tfcv days %.4f'%((24000-dt+400)/24000)); t=time.time()
    while time.time()-t<Sx: time.sleep(3)
    w('--- day',d+1); w(q('tfcv herd')); w(q('tfcv stock')); w(q('tfcv people')); w(q('tfcv farm')[:1500]); w(q('tfcv integrity'))
w(q('tfcv audit')); w(q('tfcv changed')); w(q('millenaire villages')); w('=== end')
