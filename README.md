# Communarchisme

## Description

This app is a godot project made with the help of claude code (plugin part because i don't know kotlin yet) and chatGPT (button and button pushed sprite).
The app in itself just display a button with the USSR hammer and sickle and plays the USSR anthem when pushed.
When launched, a media notification pops up in the notifications pannel and, when pushed, plays the USSR anthem, even on lock screen.

## Repository

- godot_project : The godot project of the app. It's made with godot 4.5.1.
- gradle_plugin - The gradle plugin used to display the notification. The code in itself is in gradle_plugin\plugin\src\main\java\org\godotengine\plugin\android\communarchisme and the aar files are located at gradle_plugin\plugin\build once the './gradlew assemble' command as been launched. The template for the gradle plugin is from https://github.com/m4gr3d/Godot-Android-Plugin-Template .
- Communarchisme.apk : The apk file of the app.

## Usage

To install the apk, just allow application installation from foreign source and then either put the apk on the phone and install it from the phone or from a cmd run adb install Communarchisme.apk.

To build the plugin from the sources, from a cmd inside gradle_plugin, run ./gradlew assemble.
Then put the aar files you find under gradle_plugin/plugin/build/aar/ into their respectives folder under godot_project/addons/communarchisme/bin/.

To compile the godot source, open godot 4.5.1 and import the project.godot. Then export to android.

## Author

Niels SAUVIGNON

Github : https://github.com/TicEttac

## Licenses

The license for the gradle plugin is located at gradle_plugin\LICENSE

Other than that, this project is distributed under MIT licence.
