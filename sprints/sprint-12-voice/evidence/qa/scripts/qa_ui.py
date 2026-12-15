#!/usr/bin/env python3
import subprocess, sys, re, time, os, xml.etree.ElementTree as ET
ADB="/opt/homebrew/share/android-commandlinetools/platform-tools/adb"
SERIAL="emulator-5554"
DEV=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","device")
def adb(*args, timeout=30):
    return subprocess.run([ADB,"-s",SERIAL,*args],capture_output=True,text=True,timeout=timeout)
def dump_xml(name=None):
    adb("shell","uiautomator","dump","/sdcard/ui.xml")
    if name:
        adb("exec-out","cat","/sdcard/ui.xml") # fallback
        r=subprocess.run([ADB,"-s",SERIAL,"exec-out","cat","/sdcard/ui.xml"],capture_output=True,timeout=30)
        open(os.path.join(DEV,name+".xml"),"wb").write(r.stdout)
        return r.stdout.decode("utf-8",errors="replace")
    r=subprocess.run([ADB,"-s",SERIAL,"exec-out","cat","/sdcard/ui.xml"],capture_output=True,timeout=30)
    return r.stdout.decode("utf-8",errors="replace")
def nodes(xml):
    root=ET.fromstring(xml)
    out=[]
    for n in root.iter("node"):
        rid=n.attrib.get("resource-id","")
        txt=n.attrib.get("text","")
        desc=n.attrib.get("content-desc","")
        b=n.attrib.get("bounds","")
        cls=n.attrib.get("class","")
        out.append((rid,txt,desc,b,cls,n.attrib.get("clickable","")))
    return out
def center(b):
    m=re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",b)
    x1,y1,x2,y2=map(int,m.groups())
    return (x1+x2)//2,(y1+y2)//2,x1,y1,x2,y2
def find(xml,key):
    for n in nodes(xml):
        if n[0]==key or n[1]==key or n[2]==key:
            return n
    return None
def tap(key, delay=0.15):
    xml=dump_xml()
    n=find(xml,key)
    if not n:
        print("NOT FOUND", key); print_ui(xml); return False
    x,y,*_=center(n[3])
    adb("shell","input","tap",str(x),str(y))
    time.sleep(delay)
    return True
def longpress(key, dur=2300):
    xml=dump_xml(); n=find(xml,key)
    if not n: print("NOT FOUND",key); return False
    x,y,*_=center(n[3])
    adb("shell","input","swipe",str(x),str(y),str(x),str(y),str(dur))
    time.sleep(0.3); return True
def screenshot(name):
    r=subprocess.run([ADB,"-s",SERIAL,"exec-out","screencap","-p"],capture_output=True,timeout=30)
    open(os.path.join(DEV,name+".png"),"wb").write(r.stdout)
def logcat(name=None, clear=False, grep=None):
    if clear: adb("logcat","-c")
    r=subprocess.run([ADB,"-s",SERIAL,"logcat","-d","-v","time"],capture_output=True,timeout=30)
    txt=r.stdout.decode("utf-8",errors="replace")
    if name: open(os.path.join(DEV,name+".txt"),"w",encoding="utf-8").write(txt)
    if grep:
        for line in txt.splitlines():
            if re.search(grep,line): print(line)
    return txt
def print_ui(xml=None):
    if xml is None: xml=dump_xml()
    for rid,txt,desc,b,cls,cl in nodes(xml):
        if rid or txt or desc:
            print(f"id={rid!r} text={txt!r} desc={desc!r} bounds={b} clickable={cl}")
def pid():
    r=adb("shell","pidof","com.chessie.app"); return r.stdout.strip()
if __name__=="__main__":
    cmd=sys.argv[1]
    if cmd=="dump": print_ui(dump_xml(sys.argv[2] if len(sys.argv)>2 else None))
    elif cmd=="tap": print("tap",sys.argv[2],tap(sys.argv[2]))
    elif cmd=="long": print("long",sys.argv[2],longpress(sys.argv[2], int(sys.argv[3]) if len(sys.argv)>3 else 2300))
    elif cmd=="shot": screenshot(sys.argv[2])
    elif cmd=="log": logcat(sys.argv[2] if len(sys.argv)>2 else None, grep=sys.argv[3] if len(sys.argv)>3 else None)
    elif cmd=="pid": print(pid())
