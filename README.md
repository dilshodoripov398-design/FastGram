# FastGram

Source code of **FastGram** (`uz.fastgram.messenger`), an unofficial Uzbek-language messenger built on the [Telegram Android](https://github.com/DrKLO/Telegram) open-source client and the official Telegram API.

FastGram is an independent app. It is not affiliated with or endorsed by Telegram FZ-LLC.

- Website and downloads: https://fastgram.uz/?from=github
- Privacy policy: https://fastgram.uz/privacy.html
- Questions: https://t.me/Fastgram_FAQbot

## What is different from Telegram

Ghost mode, per-chat lock, one-tap translation into Uzbek, hidden chats and a keyword filter, extra themes and a side menu. All FastGram changes are in the commit on top of the upstream Telegram history in this repository.

## Building

1. Clone with submodules: `git clone --recursive <this repo>`.
2. Copy `fastgram.properties.example` to `fastgram.properties` and fill in your own Telegram API keys (https://my.telegram.org/apps) and your own signing key. Do not use FastGram's package name or name for your own builds.
3. Build as upstream Telegram: `./gradlew :TMessagesProj_App:assembleAfatRelease`.

## License

GNU GPL v2, as the upstream Telegram Android source (see `LICENSE`).
