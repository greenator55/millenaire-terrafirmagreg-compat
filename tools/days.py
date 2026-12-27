# runs N mornings of S seconds each, writing the job tally after every day
import sys,time,re; sys.path.insert(0,'tools'); import rcon
N,Sx=int(sys.argv[1]),float(sys.argv[2])
def q(c):
    try: return rcon.run([c],timeout=110)[0]
    except Exception as e: return 'ERR '+str(e)
for d in range(N):
    m=re.search(r'(\d+)',q('time query daytime')); dt=int(m[1])%24000 if m else 0
    q('tfcv days %.4f'%((24000-dt+400)/24000)); t=time.time()
    while time.time()-t<Sx: time.sleep(2)
    q('tfcv seen'); print('day',d+1,flush=True)
