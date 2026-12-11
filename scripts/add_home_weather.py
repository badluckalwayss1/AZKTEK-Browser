from pathlib import Path

source = Path("app/src/main/java/com/azktek/browser/MainActivity.kt")
text = source.read_text(encoding="utf-8")
marker = '      <div class="grid">'
if 'id="azktek-weather"' in text:
    print("AZKTEK weather widget already present")
elif marker not in text:
    raise SystemExit("Could not find the home-screen shortcut grid insertion point")

widget = """      <style>
      .azktek-weather{width:max-content;max-width:100%;margin:2px auto 22px;padding:12px 22px;border-radius:40px;background:rgba(92,92,98,.34);border:1px solid rgba(255,255,255,.13);box-shadow:inset 0 1px 0 rgba(255,255,255,.04);backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px);display:flex;align-items:center;justify-content:center;gap:10px;color:#d1d1d5;font-size:14px;letter-spacing:.1px;white-space:nowrap}
      .azktek-weather .moon{font-size:20px;color:#c9c9d0;line-height:1}
      .azktek-weather #azktek-temp{font-variant-numeric:tabular-nums}
      </style>
      <div class="azktek-weather" aria-label="Current temperature and location">
        <span class="moon" aria-hidden="true">☾</span>
        <span id="azktek-temp">--°</span><span>,</span><span id="azktek-location">Brahmanbaria</span>
      </div>
      <script>
      (function(){
        var temp=document.getElementById('azktek-temp');
        if(!temp)return;
        function refreshAzktekWeather(){
          fetch('https://api.open-meteo.com/v1/forecast?latitude=23.96&longitude=91.11&current=temperature_2m&timezone=Asia%2FDhaka')
            .then(function(r){if(!r.ok)throw new Error('weather unavailable');return r.json();})
            .then(function(data){
              var value=data&&data.current&&data.current.temperature_2m;
              if(typeof value==='number')temp.textContent=Math.round(value)+'°';
            }).catch(function(){});
        }
        refreshAzktekWeather();
        window.setInterval(refreshAzktekWeather,1800000);
      })();
      </script>
"""
source.write_text(text.replace(marker, widget + marker, 1), encoding="utf-8")
print("Inserted transparent live temperature/location pill for Brahmanbaria")
