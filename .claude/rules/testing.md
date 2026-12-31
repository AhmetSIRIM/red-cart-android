# Testing

Red Cart is an experiment: we rebuild CoolMall in Blood and compare the two apps. The comparison only means
something if we can trust what we measure, so the tests matter here as much as the app itself. Blood is also
pre-alpha, and the tests show us where it still breaks.

| Test              | Checks                                                                 | Runs               | CoolMall | Command                                                                          |
|-------------------|------------------------------------------------------------------------|--------------------|----------|----------------------------------------------------------------------------------|
| Unit              | Logic written in Blood                                                 | Every pull request |          | `./gradlew :app:testBlood`                                                       |
| Lint              | Known Android mistakes                                                 | Every pull request |          | `./gradlew :app:lintDebug`                                                       |
| Lifecycle         | Nothing is lost on a kill, rotation or theme change                    | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Lifecycle`        |
| Gesture           | Scrolling, pulling, Back                                               | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Gesture`          |
| Category          | From the types to the products of one type                             | Every night        |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Category`         |
| Search            | From a word to the products with it in their names                     | Every night        |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Search`           |
| Me                | The pages behind the tab "Me", and what they keep                      | Every night        |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Me`               |
| Data robustness   | Damaged, outdated and very long data                                   | Every night        |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=DataRobustness`   |
| Loading           | A slow, silent or broken server                                        | Every night        |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Loading`          |
| Accessibility     | Labels, touch areas, screen reader actions                             | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Accessibility`    |
| Screenshot        | Dark theme, large text, landscape, Turkish                             | By hand            |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Screenshot`       |
| Startup benchmark | Time until the app can be used                                         | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=StartupBenchmark` |
| Frame benchmark   | Stutter while scrolling                                                | By hand            | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=FrameBenchmark`   |
| Memory leak       | Memory kept after a screen is recreated                                | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=MemoryLeak`       |
| Monkey            | Crashes under random touches                                           | Every night        | Yes      | `./gradlew :device-tests:connectedDeviceTestAndroidTest -Ptest=Monkey`           |
| All device tests  | Everything from Lifecycle to Monkey                                    | By hand            |          | `./gradlew :device-tests:connectedDeviceTestAndroidTest`                         |
| Compatibility     | The device tests on Android 10 to 17 and all sizes, most on GitHub     | Every week         |          | `./gradlew :device-tests:compatibilityGroupDeviceTestAndroidTest`                |

Run the commands in the root folder of the repository. The device tests run on every connected device.
To pick one, put `ANDROID_SERIAL=` and its name in `adb devices` before the command.

To run a test marked "CoolMall" on CoolMall, add `-Papp=CoolMall` to its command. CoolMall must be on the
device before, and get its products from us:

1. `scripts/install-coolmall.sh` builds and installs it.
2. `./gradlew :app:serveProducts` gives it our products, until you stop it.
3. `adb reverse tcp:8001 tcp:8001` lets the device reach them. The device also needs an internet connection,
   or CoolMall does not even try to load photos.

Red Cart needs none of this. In the device tests it gets its products from a server inside the test itself, which
gives the answers that `./gradlew :app:recordAnswers` has recorded from the real one.

To compare the speed of the two apps, let Red Cart ask the computer as well: start `./gradlew :app:serveProducts`, run
`adb reverse tcp:8002 tcp:8001`, and add `-Pserver=computer` to the command of Red Cart.

## All tests

- After changing the products or the product server, record its answers again with `./gradlew :app:recordAnswers`.

  Why: the device tests would go on with the old answers. A unit test fails until the recording is up to date.

- We recommend running all device tests before opening a pull request that changes how the app works or looks.

  Why: pull request checks do not run them, so a mistake would only show up at night, or not at all. Every night
  they run on a small phone with Android 11, and every week on most other devices. The emulators of GitHub are too
  slow for the frame benchmark, and the pictures are of another phone.

- Before relying on a new device test, we recommend seeing it fail on a purposely broken app and pass 5 times
  in a row on the working one.

  Why: we are trying out a pre-alpha language, which is hard enough without flaky tests. More rounds slow us
  down and find little: most flaky tests failed within the first 3. We chose 5 ourselves.

- Run the tests marked "CoolMall" on both apps: same products, same device, release builds.

  Why: the numbers of one app say little. The goal is to compare.

- Before looking for the cause of a bad number from an emulator in the app, measure it on a real phone.

  Why: on the emulator Red Cart stuttered more than CoolMall and seemed to leak memory. On a real phone it
  did neither.

- Take limits from official documentation where it has one. Otherwise set our own, and say that it is ours.

  Why: a documented limit is easier to trust than one we made up, and readers can tell the two apart.

## Each test

### Unit

- Test the logic here, uncommon cases included. Use a device only for what needs one.

  Why: these tests are fast, so they can guard every pull request.

  Source: Android Developers, "What to test in Android"
  (https://developer.android.com/training/testing/fundamentals/what-to-test)

### Lint

- Fix what lint finds.

  Why: it knows mistakes in the manifest, the resources and the Java code, which Blood does not see.

  Source: Android Developers, "Improve your code with lint checks"
  (https://developer.android.com/studio/write/lint)

### Lifecycle

- Stop the app, turn the screen and change the theme in the middle of a task, then check that the user
  is still where they were.

  Why: Android closes and rebuilds screens on its own. Blood keeps its state in native memory, so nothing
  saves it for us.

  Source: Android Developers, "Save UI states"
  (https://developer.android.com/topic/libraries/architecture/saving-states)

### Gesture

- Use the app with real touch events: fling, stop a fling, pull a sheet, go Back.

  Why: Blood handles touches itself, so Android's own scrolling and Back behavior does not come for free.

  Source: Back: Android Developers, "Core app quality guidelines"
  (https://developer.android.com/docs/quality-guidelines/core-app-quality).
  The rest is our own.

### Data robustness

- Start the app with damaged, outdated and very long saved data, and use it while nothing can be saved.

  Why: an app must not crash on a file it wrote itself, and an update may change what the file refers to.

  Source: Android Developers, "What to test in Android", which lists corrupted data and a full storage as edge cases
  (https://developer.android.com/training/testing/fundamentals/what-to-test)

### Loading

- Start and use the app while its server is slow, silent or broken, then let the server work again.

  Why: a phone loses its connection all the time. The app has to say so, offer another try and lose nothing.

  Limit: the app gives up when nothing has arrived for 10 seconds, as CoolMall does.

  Source: Android Developers, "What to test in Android", which lists network connection errors as an edge case
  (https://developer.android.com/training/testing/fundamentals/what-to-test)

### Accessibility

- Check every screen with Google's Accessibility Test Framework, and buy a product with screen reader
  actions alone.

  Why: Blood draws everything itself, so it gets none of the accessibility that Android's own buttons
  bring along.

  Limit: touch areas of at least 48dp, which is Google's advice.

  Source: Android Developers, "Make apps more accessible"
  (https://developer.android.com/guide/topics/ui/accessibility/apps)

### Screenshot

- Compare every screen with a saved picture: light, dark, landscape, and text at 200%. A few
  screens also have one in Turkish.

  Why: other tests read labels. They do not see a wrong color or a text that is cut off.

  Limit: 200% is the largest text Android offers. How much a picture may differ is our own.

  Source: Android Developers, "Screenshot testing"
  (https://developer.android.com/training/testing/ui-tests/screenshot)
  and "Features and APIs Overview" of Android 14
  (https://developer.android.com/about/versions/14/features)

### Startup benchmark

- For a comparison with CoolMall, let both apps get their products from the server on the computer.

  Why: the server inside the test is closer to the app, so Red Cart would wait less for its products than CoolMall.

- Measure cold starts, until the feed can be used. Take the numbers that count from a release
  build on a real phone.

  Why: Android's own number ends at the first frame, which may be empty. Debug builds are slower, and an
  emulator measures the computer. Nightly runs only show a change.

  Limit: none. The numbers are for comparing. CoolMall shows its logo for 1.2 seconds on purpose, which
  counts as well.

  Source: Android Developers, "App startup time"
  (https://developer.android.com/topic/performance/vitals/launch-time)
  and "Benchmark in Continuous Integration"
  (https://developer.android.com/topic/performance/benchmarking/benchmarking-in-ci)

### Frame benchmark

- Measure when frames reach the screen, as Android's compositor sees them. Fling the feed from its top every
  time. Release build, real phone and one server for both apps, as for the startup.

  Why: Blood draws with Vulkan, and Android's usual tools see only frames that Android draws itself.
  Further down the feed CoolMall stops to load more products, which would count as stutter.

  Limit: none. At 60 frames a second a frame has 16 ms, and we report the share that took over 25 ms. The
  25 ms are our own.

  Source: Android Developers, "Slow rendering"
  (https://developer.android.com/topic/performance/vitals/render)

### Memory leak

- Rebuild the screen many times and check that native memory stops growing.

  Why: Blood's memory lies outside the Java heap, where the usual leak tools do not look.

  Limit: our own. It lies between what the emulator's graphics driver keeps and what a real leak kept when we
  caused one.

  Source: Android Developers, "Capture a heap dump", for rebuilding the screen to provoke leaks
  (https://developer.android.com/studio/profile/capture-heap-dump)

### Monkey

- Send random touches with Android's Monkey, and press random real buttons. Keep the app pinned meanwhile.

  Why: nobody thinks of every order of taps. Without pinning, the Monkey leaves the app and changes the
  settings of the phone.

  Limit: our own. The message of a failure names the seed, which repeats the same touches.

  Source: Android Developers, "UI/Application Exerciser Monkey"
  (https://developer.android.com/studio/test/other-testing-tools/monkey). The pinning is our own.

### Compatibility

- Run the device tests on every Android version from 10 on, and on small and large screens, a foldable and memory
  pages of 16 KB.

  Why: on a small screen a button may lie below the edge, and older versions behave differently. On Android 10 the
  page moved under the status bar, which no newer version showed.

  Limit: our own choice of devices. The emulators of Android 9 lack the Vulkan functions Blood needs.

  Source: Android Developers, "Test different screen and window sizes"
  (https://developer.android.com/training/testing/different-screens)
  and "Scale your tests with build-managed devices"
  (https://developer.android.com/studio/test/managed-devices)

- Run `android10Phone`, `android13Tablet`, `android14Foldable` and `android15PhoneLargePages` on a computer with an ARM
  processor, such as a Mac. Put these names instead of `compatibilityGroup` in the command.

  Why: GitHub runs the other devices on its own, but its emulators of Android 10 and 13 cannot translate
  our arm64 code. The one with large memory pages runs out of memory while it translates, and the foldable draws its
  large screen so slowly that tests fail without a reason in the app.

- Do not look for wrong contrast in the weekly runs. The nightly run measures it.

  Why: GitHub has no graphics cards, so all but the small phone draw a quarter of the pixels. Everything keeps its
  size in dp, but thin letters look paler.
