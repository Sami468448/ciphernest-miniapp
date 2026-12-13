# EVERY MORNING v3: كل ما صُنع به المقطع

مونتاج لوحات سريع وحزين. المدة 28.6 ثانية، والدقة 1920×1080 بـ 24 إطارًا في الثانية. الموسيقى: Einaudi «Experience»، من 128.633 إلى 157.233 ثانية.

## المحتويات
- **`render_v3.py`:** المُصيِّر كاملًا. في أوله شرح القصة والانتقالات، والمسارات فيه نسبية إلى هذا المجلد.
- **`paintings/`:** اللوحات التسع عشرة المستعملة كما هي. مصادرها ورخصها في `SOURCES_wikimedia_commons.tsv`، وكلها ملك عام.
  - `m10_mary`، و`m10_tear`، و`m10_magdalene`: مقتطعة بنصف الدقة من أصل فايدن (208 MB). أماكنها في `m10_regions.json`.
- **`overlays/`:**
  - الخدوش والغبار، والحبيبات، وثلاثة تسريبات ضوء.
  - كلها مولَّدة بالكود عبر `tools/overlays.py`، وهو أداة مقطع SACRED.
- **`fonts/`:** الخط Cormorant Garamond المتغير، مضبوط على وزن 600. رخصته OFL.
- **`music/`:**
  - `Einaudi_Experience_original.m4a`: الملف الذي أرسلته.
  - `mix_128.633-157.233.wav`: المقطع المستعمل فعلًا. مضبوط على −14 LUFS، وفيه دخول 6 ms وخروج 1.6 ث.
  - `experience_accents_120-166s.npy`: نبرات الموسيقى المقيسة، بصيغة (زمن، قوة).
- **`tools/`:**
  - `analyse.py` و`seg.py`: تحليل الموسيقى (الضربات، النبرات، الأقسام) بـ librosa.
  - `dsp.py`: الماستر وقياس LUFS.
  - `audit.py`: فحص الفيديو، ويُخرج القطعات وشرائط الانتقالات والحركة والصوت.
  - `cuts.txt`: أزمنة اللقطات المخططة.

## التشغيل
المتطلبات: Python 3، وnumpy، وopencv-python، وPillow، وffmpeg. والفحص يحتاج أيضًا soundfile وlibrosa.

```bash
# لوحة لقطات للفحص عند أزمنة محددة
python3 render_v3.py sheet sheet.jpg 0.1,3.3,6.0,24.0,27.7

# الصورة على جزأين واحدًا بعد الآخر. الجزآن معًا يستهلكان أكثر من 8 GB من الذاكرة
python3 render_v3.py render 0 344 out/a.mp4
python3 render_v3.py render 344 686 out/b.mp4
printf "file 'a.mp4'\nfile 'b.mp4'\n" > out/list.txt
ffmpeg -f concat -safe 0 -i out/list.txt -c copy out/video.mp4

# دمج الصوت
ffmpeg -i out/video.mp4 -i music/mix_128.633-157.233.wav -c:v libx264 -crf 24 -preset slow \
       -pix_fmt yuv420p -movflags +faststart -c:a aac -b:a 256k -shortest out/Every_Morning_v3.mp4

# الفحص
python3 tools/audit.py out/Every_Morning_v3.mp4 tools/cuts.txt
```

## الأرقام المرجعية
- الضربة 0 عند 128.633 ث من الأغنية.
- الذروة على الضربة 5 (0:03.24)، وفيها الانشقاق.
- السقوط على الضربة 37 (0:24.00)، وفيه السواد.
- القطعات كلها على الإطار الذي يسبق الضربة مباشرة، أي قبلها بـ 0 إلى 41 ms.

> الموسيقى غير مرفقة هنا (المستودع عام): ضع ملف Einaudi «Experience» في music/ واقتطع 128.633–157.233 ث، أو استعمل الحزمة الكاملة المرسلة في المحادثة.
