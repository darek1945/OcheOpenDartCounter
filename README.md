# BBQQ Darts

A free, ad-free, open-source 1v1 Darts Counter for Android built with **Kotlin**, **Jetpack Compose**, and **Room**.

## Features

- **301 & 501** with configurable **First to / Best of** formats across **Legs & Sets**
- **Checkout Rules:** Double Out, Straight Out, Straight In, and Double In
- **Dual Keypad Modes:**
  - **Turn Score Mode:** Fast 1-tap pro keypad with quick buttons (`26, 41, 45, 60, 85, 100`), Remaining (`REMAINING`) target entry, and `NO SCORE`
  - **Per-Dart Mode (`S·D·T`):** Individual dart scoring (`1–20`, `Single/Double/Triple`, `25`, `BULL`, `MISS`) with automatic double-attempt tracking
- **Tournament Checkout Hints:** Live double-out checkout suggestions (`2–170`) that update in real time
- **Offline Tournament Voice Caller:** Built-in expressive voice pack (`0–180` + match calls) + System TTS & Silent modes via the pluggable `ScoreCaller` interface
- **Full Persistence & Resume:** Every visit is stored locally in Room — pause and resume matches anytime, undo even across leg & set boundaries
- **Live & Post-Match Statistics:** Separate Match & Current Leg 3-Dart Avg, First-9 Avg, Checkout %, Highest Checkout, Best Leg (fewest darts), Highest Visit, `60+ / 80+ / 100+ / 140+ / 180`
- **Leaderboard:** Podium & sortable rankings by Wins, Win %, 3-Dart Avg, Best Checkout, and 180s (filterable by All / 501 / 301)

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

## License

MIT License — see [LICENSE](LICENSE).
