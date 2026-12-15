#!/usr/bin/env python3
import json, re, sys, time, os
from pathlib import Path
import mlx_whisper
ROOT=Path(__file__).resolve().parents[5]
E=ROOT/'sprints/sprint-12-voice/evidence/qa'
voice=ROOT/'app/src/main/assets/voice'
inv=json.loads((ROOT/'tools/voice_inventory.json').read_text(encoding='utf-8'))
MODEL="/Users/etandon/.cache/huggingface/hub/models--mlx-community--whisper-large-v3-turbo/snapshots/a4aaeec0636e6fef84abdcbe3544cb2bf7e9f6fb"
raw_path=E/'asr-raw.jsonl'
done={}
if raw_path.exists():
    for line in raw_path.read_text(encoding='utf-8').splitlines():
        if line.strip():
            o=json.loads(line); done[o['sha']]=o
mode=sys.argv[1] if len(sys.argv)>1 else 'all'
if mode=='test':
    for e in inv[:5]:
        r=mlx_whisper.transcribe(str(voice/(e['sha256']+'.mp3')), path_or_hf_repo=MODEL, language='en', condition_on_previous_text=False)
        print(e['text'],'|||',r['text'])
    sys.exit(0)
t0=time.time()
with raw_path.open('a',encoding='utf-8') as out:
    for i,e in enumerate(inv):
        sha=e['sha256']
        if sha in done: continue
        r=mlx_whisper.transcribe(str(voice/(sha+'.mp3')), path_or_hf_repo=MODEL, language='en', condition_on_previous_text=False)
        obj={'sha':sha,'text':e['text'],'transcript':r['text'].strip(),'language':r.get('language')}
        out.write(json.dumps(obj,ensure_ascii=False)+'\n'); out.flush()
        if (i+1)%20==0:
            print(f'{i+1}/{len(inv)} elapsed={time.time()-t0:.1f}s', flush=True)
print(f'DONE {len(inv)} elapsed={time.time()-t0:.1f}s')
