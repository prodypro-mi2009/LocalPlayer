<div align="center">
 
<img src=".github/assets/banner.png" alt="LocalPlayer" width="100%">
 
# 🎧 LocalPlayer
 
**A local-first, audio-only music player for Android.**
No ads. No analytics. No account.
 
[![Android](https://img.shields.io/badge/Android-ARM64-3DDC84?logo=android&logoColor=white)](https://github.com/prodypro-mi2009/LocalPlayer/releases/latest)
[![Release](https://img.shields.io/github/v/release/prodypro-mi2009/LocalPlayer?label=release&color=7c4dff)](https://github.com/prodypro-mi2009/LocalPlayer/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20EL%20%7C%20DE%20%7C%20ES%20%7C%20FR-00bcd4)](#-ελληνικά)
 
[**⬇️ Download the latest APK**](https://github.com/prodypro-mi2009/LocalPlayer/releases/latest)
 
</div>
 
---
 
## 📸 Screenshots
 
<div align="center">
 
<img src="docs/screenshots/overview.png" alt="LocalPlayer screenshots" width="100%">
 
| Home | Now Playing | Lyrics | Albums |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-home.png" width="200"> | <img src="docs/screenshots/02-now-playing.png" width="200"> | <img src="docs/screenshots/03-lyrics.png" width="200"> | <img src="docs/screenshots/04-albums.png" width="200"> |
 
| Genres | Colors & blurred background | Statistics |
|:---:|:---:|:---:|
| <img src="docs/screenshots/05-genres.png" width="200"> | <img src="docs/screenshots/06-colors.png" width="200"> | <img src="docs/screenshots/07-stats.png" width="200"> |
 
<sub>Demo content only: all track names, artists, lyrics and cover art in the screenshots are invented placeholders.</sub>
 
</div>
 
---
 
## 🌟 What makes LocalPlayer different
 
Most free players either play your files *or* help you get music, and few of them look after loudness and tags properly. LocalPlayer puts it all in one free app that works on your own files:
 
| | What it does |
|---|---|
| ⬇️ **Built-in music download** | Search and download songs from YouTube / YouTube Music inside the app with `yt-dlp` and FFmpeg. No outside sites or programs. |
| 🟢 **Playlist from Spotify** | Paste the link of a *public* Spotify playlist. The app finds which songs are missing on your phone and downloads them. No Spotify login. |
| 🔊 **Automatic loudness (EBU R128)** | The app analyses your files itself and writes ReplayGain values for even volume, instead of only reading tags that already exist. By song, album or the whole library. |
| 🛡️ **Safe tag editing (Write Journal)** | Changing tags and covers goes through a transaction journal, so an interrupted write cannot corrupt your audio files. |
| 🎤 **Synced lyrics, built in** | Automatic search with LRCLIB, lyrics shown on the progress bar, and an LRC timing editor inside the app. |
| 🎯 **Your Mix, on your phone** | Smart playlists made locally from your listening stats, like the mixes of streaming services. Nothing leaves your device. |
| 🔒 **No account, no ads, no analytics** | Everything works offline. The network is used only for what you start yourself. |
 
> [!NOTE]
> To the best of our knowledge, no other free Android player combines all of these. If you know one, tell us and we will keep improving.
 
---
 
## ✨ Highlights
 
- 🎼 **Your library, your files** – scans MP3, FLAC, M4A and AAC; the audio file stays the source of truth
- ▶️ **Smooth player** – background playback (Media3), Now Playing sheet, queue, shuffle/repeat, swipe gestures
- 🫧 **Shuffle & History pill** – buttons that follow your finger as you scroll *(new in 2.0)*
- 🎤 **Lyrics** – plain and LRC, editor, optional LRCLIB search, shift all times, colour fill on the sung line
- 🏷️ **Tags & artwork** – edit one or many songs, "Details" page, custom covers, remove cover on save
- 📊 **Your Mix & Statistics** – Smart, Most played, Forgotten, Random; 7 / 30 / 90 / 365 days or all time
- 🎚️ **Audio** – automatic EBU R128 loudness analysis with ReplayGain (song, album or whole library), equalizer, sleep timer with "End of the queue"
- 📥 **Downloads** – YouTube / YouTube Music via yt-dlp and FFmpeg, plus **Playlist from Spotify** *(new in 2.0)*
- 🎨 **Personalization** – themes, dynamic colors, blurred-cover backgrounds with strength slider, fonts, genre pictures
- 💾 **Backup & restore** – import by parts, optional weekly automatic backup, crash reports saved on-device only
- 🌍 **Languages** – English, Greek, German, Spanish and French, with a Welcome guide that shows where every feature lives
- 🔔 **Notification that stays** – a resume card in quick settings, like Spotify, even after you close the app *(new in 2.1)*
- 🧩 **Widgets**, duplicate finder, `.m3u` import/export, folder re-link without losing favourites
 
> [!NOTE]
> Everything works offline. The network is used only for lyrics search, update checks and downloads you start yourself.
 
---
 
## 🚀 What's new in 2.1
 
- **Notification like Spotify** – the player card stays in quick settings as a resume card, and a headset or Bluetooth button can start the music even when the app is closed
- **German, Spanish and French**, plus a **Welcome guide** that takes you to the right setting
- **Redesigned widgets** with a large cover that adapts to the widget size
- **Softer light theme** ("Soft" and "Dim"), **cover colour across the whole app**, and many new Now Playing looks
- **Internet radio** (opt-in), tidier Settings and library pages
 
Earlier: **2.0** added the Shuffle & History pill, blurred-cover background, Playlist from Spotify, ReplayGain, duplicate finder and batch tag editing. **2.0.2** made covers load without grey-note flashes.
 
Full list: [Releases](https://github.com/prodypro-mi2009/LocalPlayer/releases)
 
---
 
## 🔮 Coming soon
 
- 🎉 **Local "Jam Session" (P2P)** – a shared queue with friends in the same room through a QR code and the local network, with song voting. No internet, no accounts. *(in a later 2.x version)*
- 🧒 **Smart Child Mode** – finds unsuitable songs by scanning the lyrics with built-in word lists, not only by the "Explicit" tag. *(planned for 2.2.5)*
 
---
 
## 📲 Installation
 
1. Open the [latest release](https://github.com/prodypro-mi2009/LocalPlayer/releases/latest).
2. Download the `.apk` file.
3. Open it on your phone and allow *Install unknown apps* for your browser or file manager if asked.
4. Launch **LocalPlayer** and choose your music folders.
 
The built-in update check (on by default, at most once a week, never installs anything without you, can be turned off in Settings > About) tells you when a new version is out.
 
> [!IMPORTANT]
> YouTube downloads work on **ARM64 (arm64-v8a)** devices only. Download only content you have the right to keep.
 
---
 
## 🔒 Privacy
 
Local-first by design: no account, no ads, no analytics. Network access is limited to LRCLIB lyrics search, the GitHub update check and YouTube downloads. There is no Spotify login in the app.
 
---
 
## 📄 License
 
LocalPlayer is open source under the **GPL-3.0** license. Third-party components keep their own licenses, and FFmpeg is listed as GPL. You can read them in the app under Settings > About.
 
---
 
## 🛠️ Built with
 
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-6750A4?logo=materialdesign&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-4285F4)
![yt-dlp](https://img.shields.io/badge/yt--dlp-FF0000?logo=youtube&logoColor=white)
![FFmpeg](https://img.shields.io/badge/FFmpeg-007808?logo=ffmpeg&logoColor=white)
 
---
 
## 🧪 Build from source
 
Requirements: JDK 17+, Android SDK (API 36), Gradle via the included wrapper.
 
```bash
# Linux / macOS
./gradlew assembleDebug
 
# Windows (PowerShell)
.\gradlew.bat assembleDebug
```
 
---
 
<details>
<summary id="-ελληνικά"><b>🇬🇷 Ελληνικά</b></summary>
 
### 🎧 LocalPlayer
 
Ένας τοπικός (local-first) music player μόνο για ήχο, για Android. Χωρίς διαφημίσεις, χωρίς analytics, χωρίς λογαριασμό. Γλώσσες: Ελληνικά, Αγγλικά, Γερμανικά, Ισπανικά και Γαλλικά.
 
#### 🌟 Τι τον κάνει διαφορετικό
 
- ⬇️ **Ενσωματωμένο κατέβασμα μουσικής (`yt-dlp`).** Αναζήτηση και απευθείας λήψη τραγουδιών από το YouTube μέσα από την εφαρμογή, χωρίς εξωτερικά sites ή προγράμματα.
- 🟢 **Playlist από Spotify.** Διαβάζει δημόσιες playlists με link, βρίσκει ποια τραγούδια λείπουν από το κινητό και τα κατεβάζει αυτόματα. Δεν χρειάζεται σύνδεση στο Spotify.
- 🔊 **Αυτόματος υπολογισμός έντασης (EBU R128).** Η εφαρμογή αναλύει η ίδια τα αρχεία και γράφει τιμές ReplayGain για ομοιόμορφη ένταση, αντί απλώς να διαβάζει έτοιμες τιμές.
- 🛡️ **Ασφαλής επεξεργασία αρχείων (Write Journal).** Οι αλλαγές σε ετικέτες (tags) και εξώφυλλα γίνονται μέσω συστήματος καταγραφής συναλλαγών, ώστε τα αρχεία ήχου να μην καταστρέφονται.
- 🎤 **Συγχρονισμένοι στίχοι μέσα στην εφαρμογή.** Αυτόματη αναζήτηση μέσω LRCLIB, προβολή πάνω στη μπάρα προόδου και ενσωματωμένος επεξεργαστής χρονισμού LRC.
- 🎯 **Προσωποποιημένες μίξεις («Your Mix»).** Έξυπνες λίστες αναπαραγωγής που φτιάχνονται τοπικά στη συσκευή βάσει των στατιστικών ακρόασης, παρόμοια με τις υπηρεσίες streaming.
- 🔔 **Ειδοποίηση που μένει** όπως στο Spotify, ακόμα και μετά το κλείσιμο της εφαρμογής *(από την 2.1)*.
 
> Απ' όσο γνωρίζουμε, καμία άλλη δωρεάν εφαρμογή Android δεν τα συνδυάζει όλα αυτά.
 
#### 🔮 Έρχονται
 
- 🎉 **Τοπικό «Jam Session» (P2P):** κοινή ουρά αναπαραγωγής με φίλους στον ίδιο χώρο μέσω QR code και τοπικού δικτύου, με ψηφοφορία τραγουδιών, χωρίς internet ή λογαριασμούς. *(σε επόμενη έκδοση 2.x)*
- 🧒 **Έξυπνη Λειτουργία Παιδιών:** αυτόματος εντοπισμός ακατάλληλων τραγουδιών σκανάροντας τους ίδιους τους στίχους με ενσωματωμένα λεξικά, και όχι μόνο με την ετικέτα «Explicit». *(έρχεται στην 2.2.5)*
 
#### Βασικά
 
Βιβλιοθήκη από τα δικά σας αρχεία (MP3, FLAC, M4A, AAC), στίχοι (απλοί και LRC), επεξεργασία tags και εξωφύλλων, Your Mix και στατιστικά, ReplayGain και equalizer, λήψεις από YouTube / YouTube Music, playlist από Spotify, αντίγραφα ασφαλείας, widgets, θέματα και θολό φόντο από το εξώφυλλο.
 
**Εγκατάσταση:** κατεβάστε το τελευταίο `.apk` από τα [Releases](https://github.com/prodypro-mi2009/LocalPlayer/releases/latest), ανοίξτε το στο κινητό και επιτρέψτε την εγκατάσταση από άγνωστες πηγές αν σας ζητηθεί.
 
**Απόρρητο:** το δίκτυο χρησιμοποιείται μόνο για αναζήτηση στίχων, έλεγχο ενημερώσεων και λήψεις που ξεκινάτε εσείς.
 
**Άδεια:** GPL-3.0.
 
</details>
 
