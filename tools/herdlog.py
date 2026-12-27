import re,sys
s=open(sys.argv[1],encoding='utf8').read()
for p in re.split(r'(?==== DAY|START)',s)[1:]:
    c={m[0]:int(m[1]) for m in re.findall(r'tfc:cow other (\w+ \w+[^=]*?)=(\d+)',p)}; print(p[:14].strip().split('\n')[0],'cows',sum(c.values()),ascii(c))
