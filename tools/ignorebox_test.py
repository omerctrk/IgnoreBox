"""IgnoreBox 0.1.5 device tests. Python 3.10+, no dependencies."""
import argparse, os, re, shutil, subprocess, time
from pathlib import Path
import xml.etree.ElementTree as ET

local = Path(__file__).resolve().parents[2] / "sdk/platform-tools/adb.exe"
adb = os.getenv("ADB") or (str(local) if local.exists() else shutil.which("adb"))
yt = "com.google.android.youtube"
app = "dev.ignorebox"

def run(*args):
    if not adb:
        raise RuntimeError("ADB bulunamadi. ADB ortam degiskenini ayarlayin.")
    p = subprocess.run([adb,*args],capture_output=True,timeout=15)
    if p.returncode:
        raise RuntimeError(p.stderr.decode(errors="replace")[:200] or "ADB hatasi")
    return p.stdout.decode(errors="replace").strip()

def shell(*args):
    return run("shell",*args)

def prefs(name):
    return ET.fromstring(shell("run-as",app,"cat",f"shared_prefs/{name}.xml"))

def check():
    if run("get-state") != "device":
        raise RuntimeError("Tek bir yetkili cihaz gerekli")
    if "versionName=0.1.5" not in shell("dumpsys","package",app):
        raise RuntimeError("IgnoreBox 0.1.5 gerekli")
    if not re.search(r'Bound services:.*dev\.ignorebox',shell("dumpsys","accessibility")):
        raise RuntimeError("Servis bagli degil")
    boot = shell("settings","get","global","boot_count")
    setting = prefs("guard").find("int[@name='youtube.shorts']")
    if setting is None or not boot.isdigit() or setting.get("value") != boot:
        raise RuntimeError("Koruma kapali")

def stats():
    if "diagnostics.xml" not in shell("run-as", app, "ls", "shared_prefs").split():
        return (0,)*10
    s = prefs("diagnostics").findtext("string[@name='records']")
    if not s:
        return (0,)*10
    nums = tuple(map(int,s.splitlines()[0].split(",")))
    if len(nums)!=10:
        raise RuntimeError("Beklenmeyen kayit bicimi")
    return nums

def foreground():
    return any("mCurrentFocus=" in x and yt+"/" in x for x in shell("dumpsys","window").splitlines())

def tree():
    raw = run("exec-out","uiautomator","dump","/dev/tty")
    a,b = raw.find("<hierarchy"),raw.rfind("</hierarchy>")
    if a<0 or b<a:
        raise RuntimeError("Ekran okunamadi")
    return ET.fromstring(raw[a:b+12])

def navigation(root):
    bar=root.find(f".//node[@resource-id='{yt}:id/pivot_bar']")
    if bar is None:
        return False,None
    home=False
    tabs=set()
    for n in bar.iter("node"):
        label=(n.get("content-desc") or n.get("text") or "").strip().lower()
        if label in ("ana sayfa","anasayfa","home") and n.get("selected")=="true":
            home=True
        if label=="shorts" and n.get("selected")=="false" and n.get("enabled")=="true":
            tabs.add(n.get("bounds",""))
    reel=any(n.get("resource-id","").split("/")[-1] in
             ("reel_watch_fragment_root","reel_player_page_container","reel_watch_player","reel_recycler")
             for n in root.iter("node"))
    return home and not reel, next(iter(tabs)) if len(tabs)==1 else None

def gesture(mode,bounds,width,height):
    x1,y1,x2,y2=map(int,re.findall(r"-?\d+",bounds))
    if not (0<=x1<x2<=width and height*.65<y1<y2<=height):
        raise RuntimeError("Sekme konumu belirsiz")
    tap=f"input tap {(x1+x2)//2} {(y1+y2)//2}"
    if mode=="rapid":
        return f"{tap}; sleep 0.08; {tap}"
    return f"{tap}; sleep 0.22; input swipe {width//2} {height*7//10} {width//2} {height*3//10} 180"

def verdict(delta,home):
    if min(delta)<0 or delta[0]>1:
        return "BELIRSIZ"
    if not home or delta[0]!=1:
        return "BASARISIZ" if any(delta) or not home else "BELIRSIZ"
    return "TEKRARLA GECTI" if delta[9] else "GECTI"

def test(mode,url):
    if mode in ("rapid","swipe","feed","search"):
        if not foreground():
            raise RuntimeError("Once YouTube ekranini acin")
        root=tree()
        home,tab=navigation(root)
        if mode!="search" and not (home and tab):
            raise RuntimeError("YouTube ana sayfasi gerekli")
        if mode=="search" and not any("search" in n.get("resource-id","") for n in root.iter()):
            raise RuntimeError("Arama ekrani dogrulanamadi")
    if mode in ("rapid","swipe"):
        size=shell("wm","size")
        w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
        command=gesture(mode,tab,w,h)
    if mode=="link":
        if not re.fullmatch(r"https://(?:www\.)?youtube\.com/shorts/[a-zA-Z0-9_-]{11}",url):
            raise RuntimeError("https://www.youtube.com/shorts/VIDEO_ID formatinda parametresiz adres gerekli")
        if foreground():
            raise RuntimeError("Once telefonun ana ekranina donun")
    before=stats()
    if mode!="link" and not foreground():
        raise RuntimeError("YouTube odakta degil")
    if mode in ("rapid","swipe"):
        shell(command)
    elif mode=="link":
        output=shell("am","start","-W","-a","android.intent.action.VIEW","-d",url,"-p",yt)
        if "Status: ok" not in output:
            raise RuntimeError("Baglanti acilamadi")
    else:
        print("SIMDI secili ekrandan tek bir Shorts videosuna dokunun (10 saniye).",flush=True)
        deadline=time.monotonic()+10
        while stats()==before and time.monotonic()<deadline:
            time.sleep(.25)
    time.sleep(5)
    home,tab=navigation(tree()) if foreground() else (False,None)
    # A transient overlay can mask the tab strip during the first dump.
    if not (home and tab) and foreground():
        home,tab=navigation(tree())
        if home and tab:
            print("Ana sayfa ikinci ekran okumasinda dogrulandi",flush=True)
    delta=tuple(b-a for a,b in zip(before,stats()))
    status=verdict(delta, bool(home and tab))
    print(mode,status,"donus",delta[0],"zaman_asimi",delta[1],"tiklama_hatasi",delta[2],
          "diger",sum(delta[3:8]),"tekrar",delta[9],"basarili_mudahale_ms",delta[8] or "-")
    return status.endswith("GECTI")

def selftest():
    sample=f"""<hierarchy><node resource-id="{yt}:id/pivot_bar"><node content-desc="Ana Sayfa" selected="true"/>
    <node content-desc="Shorts" enabled="true" selected="false" bounds="[270,2070][540,2205]"/></node></hierarchy>"""
    home,tab=navigation(ET.fromstring(sample))
    assert home and tab
    assert not navigation(ET.fromstring(sample.replace("pivot_bar","other")))[0]
    assert not navigation(ET.fromstring(sample.replace("</hierarchy>",'<node resource-id="reel_watch_fragment_root"/></hierarchy>')))[0]
    assert gesture("rapid",tab,1080,2340).count("input tap")==2
    assert "swipe" in gesture("swipe",tab,1080,2340)
    ok=(1,0,0,0,0,0,0,0,500,0)
    assert verdict(ok,True)=="GECTI"
    assert verdict(ok,False)=="BASARISIZ"
    assert verdict((0,)*10,True)=="BELIRSIZ"
    assert verdict(ok[:-1]+(1,),True)=="TEKRARLA GECTI"
    assert verdict((2,)+ok[1:],True)=="BELIRSIZ"
    print("10 kontrol gecti")

if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("mode",choices=["check","selftest","rapid","swipe","feed","search","link"])
    p.add_argument("url",nargs="?",default="")
    p.add_argument("--repeat",type=int,choices=range(1,11),default=1)
    a=p.parse_args()
    try:
        if a.mode=="selftest":
            selftest()
        else:
            check()
            if a.mode=="check":
                print("Servis ve koruma aktif. Dogrulanan donus:",stats()[0])
            else:
                for i in range(a.repeat):
                    if not test(a.mode,a.url):
                        raise SystemExit(1)
    except (RuntimeError,ET.ParseError,ValueError,AttributeError,OSError,subprocess.TimeoutExpired) as e:
        raise SystemExit(f"TEST DURDU: {e}")
