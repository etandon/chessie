#!/usr/bin/env python3
import json, subprocess, re, hashlib, sys, os, concurrent.futures
from pathlib import Path
ROOT=Path(__file__).resolve().parents[5]
E=ROOT/'sprints/sprint-12-voice/evidence/qa'
voice=ROOT/'app/src/main/assets/voice'
inv=json.loads((ROOT/'tools/voice_inventory.json').read_text(encoding='utf-8'))
INTRO={
 "Pawns march forward one square. They take diagonally!",
 "The knight jumps in an L. Two squares, then one to the side!",
 "Bishops zoom along the diagonals. They stay on one color!",
 "Rooks roll in straight lines. Across, or up and down!",
 "The queen slides straight or diagonally. She is super fast!",
 "The king takes one small step in any direction. Careful!",
 "Your king is in check! Move away, block the checker, or take it.",
 "Checkmate! The king is in check and has no escape. You win!",
 "Look for a free piece, a fork, or a back-rank mate!",
}
def run(cmd, timeout=60):
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
def analyze(entry):
    text=entry['text']; sha=entry['sha256']; path=voice/(sha+'.mp3')
    res={'text':text,'sha':sha,'fails':[]}
    if not path.is_file() or path.stat().st_size==0:
        res['fails'].append('missing_or_empty'); return res
    res['bytes']=path.stat().st_size
    p=run(['ffprobe','-v','error','-show_streams','-show_format','-of','json',str(path)])
    try:
        info=json.loads(p.stdout); st=info['streams'][0]; fmt=info['format']
    except Exception as e:
        res['fails'].append('ffprobe_parse'); return res
    res['codec']=st.get('codec_name'); res['format']=fmt.get('format_name'); res['sr']=int(st.get('sample_rate','0')); res['ch']=int(st.get('channels','0'))
    res['bitrate']=int(float(st.get('bit_rate') or fmt.get('bit_rate') or 0)); res['duration']=float(fmt.get('duration') or st.get('duration') or 0)
    if st.get('codec_name')!='mp3' or 'mp3' not in str(fmt.get('format_name','')): res['fails'].append('not_mp3')
    if res['sr']!=44100: res['fails'].append(f'sr={res["sr"]}')
    if res['ch']!=1: res['fails'].append(f'ch={res["ch"]}')
    if abs(res['bitrate']-64000)>8000: res['fails'].append(f'bitrate={res["bitrate"]}')
    maxdur=9.0 if text in INTRO else 15.0
    if not (0.2<=res['duration']<=maxdur): res['fails'].append(f'duration={res["duration"]:.3f}')
    # decode
    d=run(['ffmpeg','-v','error','-xerror','-i',str(path),'-f','null','-'])
    res['decode_ok']= d.returncode==0 and not d.stderr.strip()
    if not res['decode_ok']: res['fails'].append('decode')
    # metrics in one pass: ebur128 + silencedetect + astats
    m=run(['ffmpeg','-hide_banner','-nostats','-i',str(path),'-af','ebur128=peak=true:metadata=0,silencedetect=noise=-45dB:d=0.12,astats=metadata=0:reset=0','-f','null','-'], timeout=60)
    err=m.stderr
    # ebur128 summary section
    summary=err[err.rfind('Summary:'):] if 'Summary:' in err else ''
    im=re.search(r'I:\s*(-?[0-9.]+)\s*LUFS', summary)
    tm=re.search(r'Peak:\s*(-?[0-9.]+)\s*dBFS', summary)
    res['lufs']=float(im.group(1)) if im else float('nan')
    res['tp']=float(tm.group(1)) if tm else float('nan')
    pm=re.search(r'Peak level dB:\s*(-?[0-9.]+)', err)
    res['astats_peak']=float(pm.group(1)) if pm else float('nan')
    fm=re.search(r'Flat factor:\s*([0-9.]+)', err)
    res['flat_factor']=float(fm.group(1)) if fm else float('nan')
    inf=re.search(r'Number of Infs:\s*([0-9.]+)', err)
    res['infs']=float(inf.group(1)) if inf else float('nan')
    if abs(res['lufs']+16.0)>1.0 or res['lufs']!=res['lufs']: res['fails'].append(f'lufs={res["lufs"]}')
    if res['tp']>-1.0 or res['tp']!=res['tp']: res['fails'].append(f'tp={res["tp"]}')
    if not (res['astats_peak']<=-1.0): res['fails'].append(f'astats_peak={res["astats_peak"]}')
    if res['infs']!=0: res['fails'].append('infs')
    # silence intervals
    events=re.findall(r'silence_(start|end):\s*(-?[0-9.]+)', err)
    intervals=[]; open_s=None
    for kind,val in events:
        v=max(0.0,float(val))
        if kind=='start': open_s=v
        elif open_s is not None: intervals.append((open_s,v)); open_s=None
    if open_s is not None: intervals.append((open_s,res['duration']))
    leading=trailing=0.0; internal=[]
    if intervals:
        if intervals[0][0]<=0.05: leading=max(0.0,min(intervals[0][1],res['duration']))
        if intervals[-1][1]>=res['duration']-0.08: trailing=max(0.0,min(res['duration']-intervals[-1][0],res['duration']))
        internal=[b-a for a,b in intervals[1:-1]] if len(intervals)>2 else []
    res['leading_ms']=leading*1000; res['trailing_ms']=trailing*1000; res['max_internal_ms']=(max(internal)*1000 if internal else 0.0)
    if leading>0.25: res['fails'].append(f'leading={leading*1000:.0f}ms')
    if trailing>0.80: res['fails'].append(f'trailing={trailing*1000:.0f}ms')
    if res['max_internal_ms']>600: res['fails'].append(f'internal={res["max_internal_ms"]:.0f}ms')
    return res
def main():
    entries=inv
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        results=list(ex.map(analyze, entries))
    # write TSVs
    probe_cols=['sha','bytes','codec','format','sr','ch','bitrate','duration','decode_ok','text']
    with (E/'clip-probe.tsv').open('w',encoding='utf-8') as f:
        f.write('\t'.join(probe_cols)+'\n')
        for r in results:
            f.write('\t'.join(str(r.get(c,'')) for c in probe_cols)+'\n')
    loud_cols=['sha','duration','lufs','tp','astats_peak','infs','flat_factor','leading_ms','trailing_ms','max_internal_ms','fails','text']
    with (E/'loudness.tsv').open('w',encoding='utf-8') as f:
        f.write('\t'.join(loud_cols)+'\n')
        for r in results:
            f.write('\t'.join((f"{r.get(c):.3f}" if c in ('duration','lufs','tp','astats_peak','leading_ms','trailing_ms','max_internal_ms') and isinstance(r.get(c),float) else str(r.get(c,''))) for c in loud_cols)+'\n')
    fails=[r for r in results if r.get('fails')]
    (E/'audio-failures.txt').write_text('\n'.join(f"{r['sha']}\t{','.join(r['fails'])}\t{r['text']}" for r in fails)+('\n' if fails else 'none\n'),encoding='utf-8')
    # summary
    lufs=[r['lufs'] for r in results if 'lufs' in r]; tps=[r['tp'] for r in results if 'tp' in r]
    durs=[r['duration'] for r in results if 'duration' in r]
    import statistics
    print(f"clips={len(results)} fails={len(fails)}")
    print(f"duration min={min(durs):.3f} max={max(durs):.3f} intro_max={max((r['duration'] for r in results if r['text'] in INTRO), default=0):.3f}")
    print(f"lufs min={min(lufs):.2f} max={max(lufs):.2f} mean={statistics.mean(lufs):.2f}")
    print(f"tp min={min(tps):.2f} max={max(tps):.2f}")
    print(f"leading max={max(r['leading_ms'] for r in results):.0f}ms trailing max={max(r['trailing_ms'] for r in results):.0f}ms internal max={max(r['max_internal_ms'] for r in results):.0f}ms")
    print(f"decode_ok={sum(1 for r in results if r.get('decode_ok'))}/{len(results)}")
    print(f"bitrates={sorted(set(r['bitrate'] for r in results))} sr={sorted(set(r['sr'] for r in results))} ch={sorted(set(r['ch'] for r in results))}")
    for r in fails[:20]: print('FAIL', r['sha'][:12], r['fails'], r['text'][:70])
    (E/'audio-summary.txt').write_text('\n'.join([
        f"clips={len(results)} fails={len(fails)}",
        f"decode_ok={sum(1 for r in results if r.get('decode_ok'))}/{len(results)}",
        f"duration_min={min(durs):.3f} duration_max={max(durs):.3f} intro_max={max((r['duration'] for r in results if r['text'] in INTRO), default=0):.3f}",
        f"lufs_min={min(lufs):.2f} lufs_max={max(lufs):.2f} lufs_mean={statistics.mean(lufs):.2f}",
        f"true_peak_min={min(tps):.2f} true_peak_max={max(tps):.2f}",
        f"sample_peak_max={max(r['astats_peak'] for r in results):.2f}",
        f"leading_max_ms={max(r['leading_ms'] for r in results):.0f} trailing_max_ms={max(r['trailing_ms'] for r in results):.0f} internal_max_ms={max(r['max_internal_ms'] for r in results):.0f}",
        f"bitrates={sorted(set(r['bitrate'] for r in results))} sample_rates={sorted(set(r['sr'] for r in results))} channels={sorted(set(r['ch'] for r in results))}",
    ])+'\n',encoding='utf-8')
if __name__=='__main__': main()
