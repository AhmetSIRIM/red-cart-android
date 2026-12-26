# Red Cart

Red Cart is an experiment: how well does [Blood](https://github.com/anomalyco/blood), a very young
programming language, handle the hard parts of an Android app?

To find out, we rebuild [CoolMall](https://github.com/Joker-x-dev/CoolMallKotlin), an open source shop app
written in Kotlin and Compose, in Blood and compare the two. The goal is to learn Blood and report what it is
missing on Android, not to build a shop.

## Running it

Red Cart gets its products from a small server on the computer, also written in Blood:

1. `./gradlew :app:serveProducts` starts the server. It runs until you stop it.
2. `adb reverse tcp:8001 tcp:8001` lets the device reach it.
3. `./gradlew :app:installDebug` installs the app.

`-PserverAddress=` with an address, added to the third command, makes the app ask a server elsewhere.

## License

[MIT](LICENSE). The files copied from Blood keep their own MIT license next to them. The screens adapted from
CoolMall are under [its MIT license](licenses/CoolMall.txt). The product photos are in the public
domain: see [their sources](licenses/photos.md).
