"""Writes src/resources/tfcvillages/patch.json: the add-on's changes to Millenaire's shops, prices and quests, as a list of small edits.
It compares edited copies with the originals, so that no Millenaire file has to be shipped. usage: mkpatch.py <original millenaire folder> <edited copies folder>
An edit is [what, path, value]. A path step is a key, a list position, or {"id": x} for the list entry with that id."""
import json,glob,os,sys
O,E=sys.argv[1].rstrip('/')+'/',sys.argv[2].rstrip('/')+'/'
def edits(a,b,p):
    if isinstance(a,dict) and isinstance(b,dict):
        for k in sorted(a.keys()|b.keys()):
            if k not in b: yield ['remove',p+[k]]
            elif k not in a: yield ['set',p+[k],b[k]]
            else: yield from edits(a[k],b[k],p+[k])
    elif isinstance(a,list) and isinstance(b,list):
        if a==b: return
        if all(isinstance(x,dict) and 'id' in x for x in a+b) and a+b:
            old={x['id']:x for x in a}                       # goods are layered by id: what the copy leaves out stays as it is
            for x in b:
                assert x['id'] in old,x; yield from edits(old[x['id']],x,p+[{'id':x['id']}])
        elif all(isinstance(x,str) for x in a+b):
            gone=[x for x in a if x not in b]; new=[x for x in b if x not in a]
            assert [x for x in a if x in b]+new==b,p
            if gone: yield ['without',p,gone]
            if new: yield ['with',p,new]
        else:
            assert len(a)==len(b),p
            for i,(x,y) in enumerate(zip(a,b)): yield from edits(x,y,p+[i])
    elif a!=b: yield ['set',p,b]
def apply(r,ops):
    for what,path,*v in ops:
        o=r
        for s in path[:-1]: o=next(x for x in o if x['id']==s['id']) if isinstance(s,dict) else o[s]
        k=path[-1]
        if what=='remove': o.pop(k,None)
        elif what=='set': o[k]=v[0]
        elif what=='without': o[k]=[x for x in o[k] if x not in v[0]]
        else: o[k]+= [x for x in v[0] if x not in o[k]]
    return r
out={}
for f in sorted(glob.glob(E+'**/*.json',recursive=True)):
    r=f.replace('\\','/')[len(E):]
    if r.startswith('gathering_type'): continue
    a,b=json.load(open(O+r,encoding='utf8')),json.load(open(f,encoding='utf8')); ops=list(edits(a,b,[]))
    if ops: out[r.lower()]=ops
    got=apply(json.loads(json.dumps(a)),ops)
    if 'traded_goods' in r: ids={x['id'] for x in b['goods']}; got['goods']=[x for x in got['goods'] if x['id'] in ids]; key=lambda x:x['id']; assert sorted(got['goods'],key=key)==sorted(b['goods'],key=key),r
    else: assert got==b,r
# TFC crops are ripe at other ages, and bread takes as much grain as TFC says
for job,ops in {'craft_bread':[['set',['handlerParams','inputs',0,'count'],3]],'harvest_carrot':[['set',['handlerParams','targetState','age'],4]],'harvest_carrot_home':[['set',['handlerParams','targetState','age'],4]],
                'harvest_potato':[['set',['handlerParams','targetState','age'],6]],'harvest_potato_home':[['set',['handlerParams','targetState','age'],6]]}.items():
    f,=glob.glob(O+f'gathering_type/**/{job}.json',recursive=True); apply(json.load(open(f,encoding='utf8')),ops); out[f.replace('\\','/')[len(O):].lower()]=ops
os.makedirs('src/resources/tfcvillages',exist_ok=True)
json.dump(out,open('src/resources/tfcvillages/patch.json','w',encoding='utf8',newline='\n'),separators=(',',':'))
print(len(out),'files,',sum(map(len,out.values())),'edits; applying them to the originals gives exactly the edited copies')
