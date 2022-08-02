const IS_DEV = process.env.APP_VARIANT === "development";

export default {
    "name": IS_DEV ? "Prio (Dev)" : "Prio",
    "slug": "prio",
    "version": "1.0.0",
    "orientation": "portrait",
    "icon": "./assets/images/icon.png",
    "scheme": "prio",
    "userInterfaceStyle": "automatic",
    "updates": {
        "fallbackToCacheTimeout": 0
    },
    "assetBundlePatterns": [
        "**/*"
    ],
    "ios": {
        bundleIdentifier: IS_DEV ? "com.prio.dev" : "com.prio",
        "supportsTablet": true
    },
    "android": {
        "package": IS_DEV ? "com.prio.dev" : "com.prio"
    },
    "web": {
        "favicon": "./assets/images/favicon.png"
    }
}