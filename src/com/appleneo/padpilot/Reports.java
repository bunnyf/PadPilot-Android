package com.appleneo.padpilot;

// Composite HID: keyboard 1, relative mouse 2, Consumer Control 3.
// Report IDs are passed separately to BluetoothHidDevice.
final class Reports {
    static final int KEYS = 1, MOUSE = 2, CONSUMER = 3;
    static final int AC_BACK = 1, AC_HOME = 2;
    private static final byte[] KEYBOARD_MAP = {
        0x05, 0x01, 0x09, 0x06, (byte)0xA1, 0x01, (byte)0x85, 0x01, 0x05, 0x07, 0x19, (byte)0xE0,
        0x29, (byte)0xE7, 0x15, 0x00, 0x25, 0x01, 0x75, 0x01, (byte)0x95, 0x08, (byte)0x81, 0x02,
        0x75, 0x08, (byte)0x95, 0x01, (byte)0x81, 0x01, 0x19, 0x00, 0x29, 0x73, 0x25, 0x73,
        (byte)0x95, 0x06, (byte)0x81, 0x00, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05, 0x25, 0x01,
        0x75, 0x01, (byte)0x95, 0x05, (byte)0x91, 0x02, 0x75, 0x03, (byte)0x95, 0x01, (byte)0x91, 0x01,
        (byte)0xC0,
    };
    private static final byte[] MOUSE_MAP = {
        0x05, 0x01, 0x09, 0x02, (byte)0xA1, 0x01, (byte)0x85, 0x02, 0x09, 0x01, (byte)0xA1,
        0x00, 0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x75,
        0x01, (byte)0x95, 0x03, (byte)0x81, 0x02, 0x75, 0x05, (byte)0x95, 0x01, (byte)0x81, 0x01, 0x05,
        0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, (byte)0x81, 0x25, 0x7F, 0x75,
        0x08, (byte)0x95, 0x03, (byte)0x81, 0x06, (byte)0xC0, (byte)0xC0,
    };
    // Two independent bits. Keyboard Page Home (0x4a) would move the text cursor.
    private static final byte[] CONSUMER_MAP = {
        0x05,0x0c, 0x09,0x01, (byte)0xa1,0x01, (byte)0x85,CONSUMER,
        0x15,0x00, 0x25,0x01, 0x75,0x01, (byte)0x95,0x02,
        0x0a,0x24,0x02, // AC Back
        0x0a,0x23,0x02, // AC Home
        (byte)0x81,0x02, 0x75,0x06, (byte)0x95,0x01, (byte)0x81,0x01, (byte)0xc0
    };
    static final byte[] SDP = new byte[KEYBOARD_MAP.length+MOUSE_MAP.length+CONSUMER_MAP.length];
    static {
        System.arraycopy(KEYBOARD_MAP,0,SDP,0,KEYBOARD_MAP.length);
        System.arraycopy(MOUSE_MAP,0,SDP,KEYBOARD_MAP.length,MOUSE_MAP.length);
        System.arraycopy(CONSUMER_MAP,0,SDP,KEYBOARD_MAP.length+MOUSE_MAP.length,CONSUMER_MAP.length);
    }
    static byte[] single(boolean keyboard) {
        return (keyboard?KEYBOARD_MAP:MOUSE_MAP).clone();
    }
    static byte[] consumer(int mask){
        if(mask!=0 && mask!=AC_BACK && mask!=AC_HOME)throw new IllegalArgumentException("Invalid navigation key");
        return new byte[]{(byte)mask};
    }
    static byte[] key(int code, int mods) {
        return new byte[]{(byte)mods,0,(byte)code,0,0,0,0,0};
    }
    private static byte clamp(int n) { return (byte)Math.max(-127,Math.min(127,n)); }
    static byte[] mouse(int press, int x, int y, int scroll, boolean boot) {
        byte b = (byte)(press & 7);
        if (boot) return new byte[]{b,clamp(x),clamp(y)};
        return new byte[]{b,clamp(x),clamp(y),clamp(scroll)};
    }
    // BLE may be slower than the touchscreen. Merge adjacent motion only, keeping
    // button edges, wheel ticks, reversals and HID range boundaries intact.
    static boolean mergeMotion(byte[] tail,int mask,int x,int y,int wheel){
        if(tail[0]!=mask || wheel!=0 || (tail.length>3&&tail[3]!=0)
                || (tail[1]==0&&tail[2]==0) || (x==0&&y==0)
                || tail[1]*x<0 || tail[2]*y<0)return false;
        x+=tail[1];y+=tail[2];
        if(Math.abs(x)>127||Math.abs(y)>127)return false;
        tail[1]=(byte)x;tail[2]=(byte)y;return true;
    }
}
