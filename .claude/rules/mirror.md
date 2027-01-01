# Mirror

- Rebuild [CoolMall](https://github.com/Joker-x-dev/CoolMallKotlin/tree/v1.1.2) in Blood and compare the two apps.
  CoolMall is an open source Android shop app, and its MIT license allows this. Do not copy anything the
  license does not cover, product photos included.

  Why: our goal is to try Blood on the hard parts of a common kind of Android app, not to build a product.
  Mirroring an existing app saves us from thinking about its domain and features.

- Stay on this version of CoolMall, also when a newer one is out. Keep everything else, such as Blood and the
  GitHub Actions, on the latest version.

  Why: if CoolMall changed too, we could not tell whether a difference comes from us or from its update. The
  latest Blood shows which gaps are still open.

- Keep all invented content, such as products, prices and photos, in folders named `dummy-data`, and
  list where every photo comes from in `licenses/`.

  Why: CoolMall's MIT license does not cover its product content, so we use our own, and readers can
  see at once which data is not real.
