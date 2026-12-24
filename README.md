# Island

Live activities around your front camera, built with Material 3 Expressive.

Island grew out of [Essentials](https://github.com/sameerasw/essentials). It works on its own, and connects to Essentials for features that need Shizuku or Root.

> Early development.

## Building

Island uses `island-sdk` and `island-bridge` from the Essentials repository, so clone both side by side:

```bash
git clone https://github.com/sameerasw/essentials.git
git clone https://github.com/sameerasw/island.git Island
cd Island
./gradlew assembleDebug
```

If your Essentials clone or fork is somewhere else, set `essentials.dir=/path/to/essentials` in `local.properties`, or pass `-PessentialsDir=/path/to/essentials`.

The island itself lives in `island-core`, a library. `app` is the standalone app around it.

Requires JDK 21 and the latest stable Android Studio.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) before starting on a new feature.

## License

[MIT](LICENSE)
