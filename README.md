# What to Wear

An Android home screen widget. Today's top temperature, tomorrow's, and what to put on.

![The widget](app/src/main/res/drawable-nodpi/preview.png)

## Install it

Download: https://github.com/PPaterson/what-to-wear-widget/releases/latest/download/WhatToWear.apk

1. Open the link on an Android phone (Android 9 or later) and open the file.
2. If the phone asks, allow installs from that app. On a Samsung Galaxy, turn off Auto Blocker first: Settings, Security and privacy, Auto Blocker. Turn it back on afterwards.
3. Open What to Wear, type your suburb and pick it.
4. Tap Add to home screen.

Hold down on the widget to resize it. Tap it to change the suburb.

## Change what it says

The clothes and the temperature limits are in [Outfit.java](app/src/main/java/app/whattowear/Outfit.java). Every push to `main` tests the app, tries it on an emulated phone and puts a new version at the link above.

The draft release called `signing-key` holds the key that signs updates. Keep it as a draft.

## Privacy

No account, no tracking and no location permission. The phone sends the rounded position of the suburb you picked to the weather services, and nothing else.

## Credits

Weather: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0) and [MET Norway](https://api.met.no/) (CC BY 4.0). Numerals: outlines from Playfair Display, under the [SIL Open Font License](licenses/PlayfairDisplay-OFL.txt).
