package com.lizard.hsknowledge;

import android.media.*;
import android.content.Context;

final class WordVoice {
    static final String ONLY = "word_voice_headphones", TIMES = "word_voice_times", SPEED = "word_voice_speed";
    static int times(int n) { return n >= 1 && n <= 3 ? n : 1; }
    static int speed(int n) { return n == 75 || n == 125 ? n : 100; }
    static boolean headset(int type) {
        return type == AudioDeviceInfo.TYPE_WIRED_HEADSET || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                || type == AudioDeviceInfo.TYPE_USB_HEADSET || type == AudioDeviceInfo.TYPE_BLE_HEADSET;
    }
    static AudioDeviceInfo output(Context c) {
        if (android.os.Build.VERSION.SDK_INT < 24) return null;
        AudioManager manager = (AudioManager)c.getSystemService(Context.AUDIO_SERVICE);
        if (manager != null) for (AudioDeviceInfo device : manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            if (headset(device.getType())) return device;
        return null;
    }
    static boolean route(MainActivity a, MediaPlayer mp, Runnable stop) {
        AudioDeviceInfo device = output(a);
        if (device == null || android.os.Build.VERSION.SDK_INT < 24 || !mp.setPreferredDevice(device)) return false;
        mp.addOnRoutingChangedListener(router -> {
            AudioDeviceInfo actual = router.getRoutedDevice();
            if (actual == null || actual.getId() != device.getId()) stop.run();
        }, new android.os.Handler(android.os.Looper.getMainLooper()));
        return true;
    }
}
