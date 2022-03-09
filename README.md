# Envoy
Envoy is a cross-platform Taskwarrior client that runs on Web, Android, iOS, Windows, and MacOS.

## Development
### Prerequisites
Make sure you have Node/npm and expo (`npm install -g expo-cli`). Then run `npm install` in the root directory.

### Running locally
```
- npm start # you can open iOS, Android, or web from here, or run them directly with the commands below.
- npm run android
- npm run ios # requires an iOS device or macOS for access to an iOS simulator
- npm run web
```

## Ideas
- Use this for desktop apps: https://microsoft.github.io/react-native-windows/
- Use this for design: https://developer.microsoft.com/en-us/fluentui#/
- Copy views from Foreground as MVP

Post MVP
- light/dark mode support
- UDA support
- raw json edit support
- auto sync on every modification
- Support multiple taskserver connections
- Implement tasksh review
- pin/touch/biometric lock
