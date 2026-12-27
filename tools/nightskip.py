# while a long run is going, jumps over the dead of night
import sys,time,re,os; sys.path.insert(0,'tools'); import rcon
P=sys.argv[1]
while not open(P,encoding='utf8').read().rstrip().endswith('END'):
    try:
        m=re.search(r'(\d+)',rcon.run(['time query daytime'],timeout=60)[0]); d=int(m[1])%24000
        if 15500<=d<22500: rcon.run(['tfcv days %.4f'%((23300-d)/24000)],timeout=60)
    except Exception: pass
    time.sleep(4)
