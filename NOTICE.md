# Attribution
- The Binder interface files in `aidl/` come from Spocky's [Projectivy Wallpaper Provider template](https://github.com/spocky/projectivy-plugin-wallpaper-provider), revision 60ec7b4306ab16dac83ea10ed9b81f5670b51ee3. The Java Parcelable adapters implement its API v1 wire format. Apache License 2.0; see LICENSE-Apache-2.0.
- This is a separate, unofficial plugin; it does not alter Projectivy.
- The weather data comes from [Open-Meteo](https://open-meteo.com/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). TV Style rounds values and displays localized labels and symbols. The bundled endpoint is intended for personal, non-commercial testing. Check its terms before use in a business or redistribution.
- Vietnamese lunisolar dates are calculated offline at UTC+7 using astronomical formulas from Jean Meeus, *Astronomical Algorithms*, 2nd ed., chapters 25 and 49, and the traditional month-11/winter-solstice and major solar term rules. Delta-T approximation: [NASA eclipse polynomial expressions](https://eclipse.gsfc.nasa.gov/SEcat5/deltatpoly.html). Supported display years: 2000–2050.

## Location data

- Vietnamese place names and WGS84 coordinates adapted from the [GeoNames Vietnam extract](https://download.geonames.org/export/dump/VN.zip), © [GeoNames](https://www.geonames.org/), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Selected locations, localized names and rounded coordinates. Data provided as is.
- Optional [Open-Meteo place search](https://open-meteo.com/en/docs/geocoding-api) uses GeoNames. Optional IP estimates use [IPWHOIS.io](https://ipwhois.io/documentation) via ipwho.is. Review the providers' current terms before commercial deployment.

## Vietnamese province names

The offline place groups follow [Vietnam’s current administrative directory](https://danhmuchanhchinh.nso.gov.vn/DiaBan1.aspx), [Resolution 202/2025/QH15](https://xaydungchinhsach.chinhphu.vn/chi-tiet-34-don-vi-hanh-chinh-cap-tinh-tu-12-6-2025-119250612141845533.htm) and [Decision 19/2025/QĐ-TTg](https://xaydungchinhsach.chinhphu.vn/bang-danh-muc-va-ma-so-cua-34-tinh-thanh-moi-cac-don-vi-hanh-chinh-cap-xa-moi-11925070418263625.htm). Location names identify forecast points. Province names and codes reflect the 2026 administrative directory.

## QR Code generator

The four Java source files in `src/io/nayuki/qrcodegen/` are from
[Project Nayuki's QR Code generator v1.8.0](https://github.com/nayuki/QR-Code-generator/tree/v1.8.0/java/src/main/java/io/nayuki/qrcodegen).

Copyright (c) Project Nayuki. (MIT License)
https://www.nayuki.io/page/qr-code-generator-library

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to
use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
the Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:
- The above copyright notice and this permission notice shall be included in
  all copies or substantial portions of the Software.
- The Software is provided "as is", without warranty of any kind, express or
  implied, including but not limited to the warranties of merchantability,
  fitness for a particular purpose and noninfringement. In no event shall the
  authors or copyright holders be liable for any claim, damages or other
  liability, whether in an action of contract, tort or otherwise, arising from,
  out of or in connection with the Software or the use or other dealings in the
  Software.

## TV Style launcher artwork

Mộc Châu, Vietnam. Photograph by [Linh Pham](https://unsplash.com/photos/photo-of-mountains-Ud8fi9jG44g), used under the [Unsplash License](https://unsplash.com/license). The launcher uses a square crop for its icon and a landscape crop with the TV Style wordmark for its banner.

## TV Style 2.21 public wallpapers

The three photographs below are used under the [Unsplash License](https://unsplash.com/license). Each is supplied in 16:9 at 4K resolution and in two smaller sizes for previews. Individual photographers retain their rights.

- Núi Cook — [Wallhaven 5y6m35](https://wallhaven.cc/w/5y6m35) · [Nick Da Fonseca](https://unsplash.com/photos/a-scenic-view-of-a-mountain-range-with-a-lake-in-the-foreground-lzVW4pEEcqk)
- Thung lũng Funes — [Wallhaven vp3dep](https://wallhaven.cc/w/vp3dep) · [Luca Bravo](https://unsplash.com/photos/aerial-photography-of-houses-on-green-field-viewing-mountain-under-white-and-gray-sky-during-daytime-Yq9MFJpafAg)
- Đồng quê Thụy Điển — [Wallhaven 3qg623](https://wallhaven.cc/w/3qg623) · [Peter van der Meulen](https://unsplash.com/photos/green-grass-field-under-blue-sky-during-daytime-4jJ9dzUd4zg)
