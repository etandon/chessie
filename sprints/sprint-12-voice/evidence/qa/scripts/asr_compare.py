#!/usr/bin/env python3
import json, re, sys
from pathlib import Path
E=Path(__file__).resolve().parents[1]
raw=[json.loads(l) for l in (E/'asr-raw.jsonl').read_text(encoding='utf-8').splitlines() if l.strip()]
ONES={'zero':0,'one':1,'two':2,'three':3,'four':4,'five':5,'six':6,'seven':7,'eight':8,'nine':9,'ten':10,'eleven':11,'twelve':12,'thirteen':13,'fourteen':14,'fifteen':15,'sixteen':16,'seventeen':17,'eighteen':18,'nineteen':19,'twenty':20,'thirty':30,'forty':40,'fifty':50,'sixty':60,'seventy':70,'eighty':80,'ninety':90}
UNITS={'zero':'zero','one':'one','two':'two','three':'three','four':'four','five':'five','six':'six','seven':'seven','eight':'eight','nine':'nine'}
CANON={'grey':'gray','colour':'color','ok':'okay','check-mate':'checkmate'}
def normalize(s):
    s=s.lower().replace('’',"'").replace('–','-').replace('—','-')
    s=re.sub(r"[^a-z0-9'\-\s]",' ',s)
    s=re.sub(r'\s+',' ',s).strip()
    toks=s.split()
    out=[]
    for t in toks:
        t=t.strip("-")
        if not t: continue
        # split hyphenated number words/compounds into separate tokens (but keep checkmate etc)
        parts=t.split('-') if '-' in t else [t]
        for p in parts:
            if not p: continue
            if p.isdigit():
                n=int(p)
                # convert number to words then tokens
                if n<20: out+= [k for k,v in ONES.items() if v==n] if n>0 else ['zero']
                elif n<100:
                    tens=(n//10)*10; rem=n%10
                    tw=[k for k,v in ONES.items() if v==tens][0]
                    out.append(tw)
                    if rem: out.append([k for k,v in ONES.items() if v==rem][0])
                else: out.append(p)
            else:
                p=CANON.get(p,p)
                out.append(p)
    # join leading "a" vs "uh"? no.
    return out
def wer(ref,hyp):
    r=ref; h=hyp
    # Levenshtein on words
    n,m=len(r),len(h)
    dp=list(range(m+1))
    for i in range(1,n+1):
        prev=dp[0]; dp[0]=i
        for j in range(1,m+1):
            cur=dp[j]
            dp[j]=min(dp[j]+1, dp[j-1]+1, prev+(0 if r[i-1]==h[j-1] else 1))
            prev=cur
    return dp[m]
rows=[]; fails=[]
for o in raw:
    ref=normalize(o['text']); hyp=normalize(o['transcript'])
    dist=wer(ref,hyp); w=dist/max(1,len(ref))
    exact=ref==hyp
    verdict='PASS' if w<=0.1 else ('REVIEW' if w<=0.25 else 'FAIL')
    rows.append((o['sha'],o['text'],o['transcript'],' '.join(ref),' '.join(hyp),dist,f'{w:.2f}',verdict))
    if verdict!='PASS': fails.append(rows[-1])
cols=['sha','text','asr_transcript','normalized_expected','normalized_asr','wer_words','wer','verdict']
with (E/'asr.tsv').open('w',encoding='utf-8') as f:
    f.write('\t'.join(cols)+'\n')
    for r in rows: f.write('\t'.join(str(x) for x in r)+'\n')
with (E/'asr-mismatches.tsv').open('w',encoding='utf-8') as f:
    f.write('\t'.join(cols)+'\n')
    for r in fails: f.write('\t'.join(str(x) for x in r)+'\n')
from collections import Counter
c=Counter(r[7] for r in rows)
print('total',len(rows),dict(c),'mean_wer',sum(float(r[6]) for r in rows)/len(rows))
print('exact normalized', sum(1 for r in rows if r[3]==r[4]))
for r in fails:
    print(r[7], f"wer={r[6]}", r[5], '| REF:', r[1], '| ASR:', r[2])
# term checks
terms=['chessie','checkmate','knight','diagonal','diagonally','diagonals','escape','checker','rook','bishop','queen','pawn','king','ell']
print('--- term occurrences in ASR ---')
for o in raw:
    hyp=normalize(o['transcript']); ref=normalize(o['text'])
    if 'chessie' in ref or 'chessie' in hyp:
        print('CHESSIE ref=',o['text'],'| asr=',o['transcript'])
    if 'escape' in ref:
        print('ESCAPE ref=',o['text'],'| asr=',o['transcript'])
