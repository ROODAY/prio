# Prio

Prio is a cross-platform Taskwarrior client that runs on Web, Android, iOS, Windows, and MacOS.

## Development

### Prerequisites

Make sure you have Node/npm and expo (`npm install -g expo-cli`). Then run `npm install` in the root directory. Run `eas credentials` to download credentials

```
PS R:\Documents\GitHub\Prio-Frontend> node --version
v16.14.0
PS R:\Documents\GitHub\Prio-Frontend> npm --version
8.12.1
```

### Running locally

```
- npm start # you can open iOS, Android, or web from here, or run them directly with the commands below.
- npm run android
- npm run ios # requires an iOS device or macOS for access to an iOS simulator
- npm run web
```

### Generating APK

```
eas build -p android --profile preview
```

## Ideas

MVP

- Target Android and Web
- Use this for design: https://developer.microsoft.com/en-us/fluentui#/
- Copy views from Foreground as MVP
- Ability to delete tasks instead of just completing them
- Low friction, needs to be as simple as google tasks
- Sorting options in addition to filtering
- Adhere to this spec: https://taskwarrior.org/docs/design/client.html
- Example client, we'll need to make one in TS: https://github.com/aaschmid/taskwarrior-java-client

Post MVP

- light/dark mode support
- Use this for desktop apps: https://microsoft.github.io/react-native-windows/
- UDA support
- raw json edit support
- auto sync on every modification
- Support multiple taskserver connections
- Implement tasksh review
- pin/touch/biometric lock
- Hard mode, where it forces you to fill out all/certain fields before saving a task. Maybe a medium mode where it warns you before you exit the task that there are fields to fill out. Needs to be configurable so you can set what fields you want. Could be integrated with the review system.
- For stuff like configurable fields for hard mode, where do store this data? Does taskserver allow us to store arbitrary data?
- Eventually move to a custom backend that is easier to setup, and provide a hosted solution for users who don't want to roll their own

## TODO

- rip out diffsync, instead use a queue of diffs. Whenever a change happens, diff the task and apply diff locally. Store diff in a queue and if connection exists, apply the diff/post request, and upon success returned from request, dequeue. Empty queue means fully synced. This can be improved in the future by storing diffs serverside with timestamps (like git) and replay diffs based on timestamp
