package com.appleneo.padpilot;

import android.bluetooth.*;
import android.os.Handler;
import java.util.Arrays;
import static android.bluetooth.BluetoothHidDevice.*;
import static android.bluetooth.BluetoothProfile.*;

/** One foreground registration. A closed instance ignores all late callbacks. */
final class Bridge implements BluetoothProfile.ServiceListener {
    final Pilot ui;
    final BluetoothAdapter adapter;
    final Handler timer;
    BluetoothHidDevice proxy;
    BluetoothDevice remote;
    private BluetoothDevice target;
    private boolean closed, requested, registered, boot;
    private int buttons;
    private byte leds;
    private Runnable deadline;

    Bridge(Pilot activity, BluetoothAdapter bluetooth, BluetoothDevice target) {
        this.target=target;
        ui=activity; adapter=bluetooth; timer=new Handler(ui.getMainLooper());
    }
    private void waitFor(String error) {
        clearTimer();
        deadline=()->{ if (!closed) fail(error); };
        timer.postDelayed(deadline,12000);
    }
    private void clearTimer(){ if(deadline!=null) timer.removeCallbacks(deadline); }
    private void fail(String error) {
        if (closed) return;
        close();
        ui.failure(error);
    }
    void start() {
        try {
            ui.step(1,"正在准备蓝牙键鼠…");
            waitFor("B2 · 手机的蓝牙键鼠服务没有响应，请重试。");
            if(!adapter.getProfileProxy(ui,this,HID_DEVICE))
                fail("B1 · 系统拒绝提供 HID Device 服务。请确认手机蓝牙已打开。");
        } catch(RuntimeException | LinkageError e) { fail(ui.t("B3 · HID 服务不可用 · ")+e.getClass().getSimpleName()); }
    }
    @Override public void onServiceConnected(int kind,BluetoothProfile profile) {
        if(closed) {
            try { adapter.closeProfileProxy(kind,profile); } catch(RuntimeException ignored){}
            return;
        }
        if(kind!=HID_DEVICE || !(profile instanceof BluetoothHidDevice)){
            fail("B4 · 系统没有返回键鼠设备接口。");return;
        }
        proxy=(BluetoothHidDevice)profile;
        clearTimer();
        tryRegistration(0);
    }
    private void tryRegistration(int attempt) {
        if(closed || registered) return;
        try {
            ui.step(2,"正在准备蓝牙键鼠…");
            byte kind=SUBCLASS1_COMBO;
            byte[] data=Reports.SDP;
            if(attempt==2){ kind=SUBCLASS1_KEYBOARD;data=Reports.single(true); }
            if(attempt==3){ kind=SUBCLASS1_MOUSE;data=Reports.single(false); }
            BluetoothHidDeviceAppSdpSettings sdp=new BluetoothHidDeviceAppSdpSettings(
                "PadPilot","Keyboard and mouse","PadPilot",kind,data);
            // Try explicit best-effort parameters as well as Android's null defaults.
            BluetoothHidDeviceAppQosSettings qos=attempt==1
                ? new BluetoothHidDeviceAppQosSettings(BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                    0,0,0,BluetoothHidDeviceAppQosSettings.MAX,BluetoothHidDeviceAppQosSettings.MAX)
                : null;
            requested=proxy.registerApp(sdp,qos,qos,ui.getMainExecutor(),callback);
            if(requested){
                mode=attempt;
                waitFor("C2 · 键鼠注册回调超时。保持应用在前台重试。");
            } else if(attempt<3){
                timer.postDelayed(()->tryRegistration(attempt+1),1100);
            } else fail("C1 · 无法启用蓝牙键鼠，请检查手机蓝牙后重试。");
        } catch(RuntimeException | LinkageError e) { fail(ui.t("C3 · 注册失败 · ")+e.getClass().getSimpleName()); }
    }
    int mode;
    @Override public void onServiceDisconnected(int kind) {
        if (!closed) fail("B5 · 蓝牙服务已断开，请重新检测。");
    }
    private final BluetoothHidDevice.Callback callback=new BluetoothHidDevice.Callback() {
        @Override public void onAppStatusChanged(BluetoothDevice host,boolean active){
            if(closed) return;
            if(registered&&active)return;
            clearTimer();
            registered=active;
            if(!active){fail("C4 · 键鼠未注册或注册已失效。保持应用在前台重试。");return;}
            try {
                for(BluetoothDevice device:proxy.getConnectedDevices()){
                    if(accepts(device)){connected(device);return;}
                }
            } catch(RuntimeException ignored){}
            if(remote==null){
                if(target!=null)connect(target);else ui.ready();
            }
        }
        @Override public void onConnectionStateChanged(BluetoothDevice device,int state) {
            if(closed || !registered || device==null) return;
            if(!accepts(device))return;
            if(state==STATE_CONNECTED) connected(device);
            if(state==STATE_DISCONNECTED) {
                clearTimer();
                remote=null;target=null; buttons=0; boot=false; leds=0;
                ui.ready(); ui.note("已断开，可以从已配对列表重连。");
            }
            if(state==STATE_CONNECTING) ui.note("正在连接所选设备…");
        }
        @Override public void onVirtualCableUnplug(BluetoothDevice device){
            if(!closed && device.equals(remote)) onConnectionStateChanged(device,STATE_DISCONNECTED);
        }
        @Override public void onSetProtocol(BluetoothDevice device,byte mode){
            if(!closed && accepts(device)) boot=mode==PROTOCOL_BOOT_MODE;
        }
        @Override public void onGetReport(BluetoothDevice device,byte type,byte id,int size){
            if(closed||!accepts(device))return;
            try {
                byte[] data;
                if(type==REPORT_TYPE_INPUT && id==Reports.KEYS) data=Reports.key(0,0);
                else if(type==REPORT_TYPE_INPUT && id==Reports.MOUSE) data=Reports.mouse(buttons,0,0,0,boot);
                else if(type==REPORT_TYPE_INPUT && id==Reports.CONSUMER && !boot && mode<2) data=Reports.consumer(0);
                else if(type==REPORT_TYPE_OUTPUT && id==Reports.KEYS) data=new byte[]{leds};
                else {proxy.reportError(device,ERROR_RSP_INVALID_RPT_ID);return;}
                proxy.replyReport(device,type,id,size>0 && size<data.length ? Arrays.copyOf(data,size) : data);
            } catch(RuntimeException e) { ui.note("无法响应设备的状态查询"); }
        }
        @Override public void onSetReport(BluetoothDevice device,byte type,byte id,byte[] data){
            if(closed||!accepts(device))return;
            boolean ok=type==REPORT_TYPE_OUTPUT && id==Reports.KEYS && data!=null && data.length==1;
            if(ok) leds=data[0];
            try {proxy.reportError(device,ok?ERROR_RSP_SUCCESS:ERROR_RSP_INVALID_PARAM);}
            catch(RuntimeException ignored){}
        }
        @Override public void onInterruptData(BluetoothDevice device,byte id,byte[] data) {
            if(!closed && accepts(device) && id==Reports.KEYS && data!=null && data.length==1) leds=data[0];
        }
    };
    private boolean accepts(BluetoothDevice device){
        return device!=null&&(remote==null||remote.equals(device))&&(target==null||target.equals(device));
    }
    void connect(BluetoothDevice device) {
        if(!registered || closed || remote!=null) return;
        target=device;
        ui.waitForDevice(adapter,target);
        try {
            if(proxy.connect(device)){
                waitFor("未收到设备回应，请确认对方蓝牙已打开后重试。");
            }else{
                ui.ready();
                ui.note("D1 · 连接请求被拒，请在目标设备蓝牙页面点选手机。");
            }
        } catch(RuntimeException e){
            ui.ready();
            ui.note(ui.t("D2 · 无法发起连接 · ")+e.getClass().getSimpleName());
        }
    }
    private void connected(BluetoothDevice device){
        if(device.equals(remote))return;
        clearTimer();
        remote=device; ui.connected(device);
    }
    private boolean send(int id,byte[] body) {
        if(remote==null || !registered || closed) return false;
        if(mode==2 && id!=Reports.KEYS || mode==3 && id!=Reports.MOUSE) {
            ui.note(mode==2?"当前只注册了键盘。":"当前只注册了鼠标。");return false;
        }
        try {
            if(proxy.sendReport(remote,id,body))return true;
            if(id!=Reports.CONSUMER || body[0]==0)ui.note("E1 · 系统未接受输入，请检查蓝牙连接。");
        } catch(RuntimeException e) { ui.note(ui.t("E2 · 发送失败 · ")+e.getClass().getSimpleName()); }
        return false;
    }
    boolean consumer(int mask){
        if(boot || mode>=2 || !send(Reports.CONSUMER,Reports.consumer(mask)))return false;
        if(!send(Reports.CONSUMER,Reports.consumer(0)))send(Reports.CONSUMER,Reports.consumer(0));
        return true;
    }
    boolean bootMouse(){return boot;}
    void mouse(int btn,int dx,int dy,int wheel) {
        buttons=btn;
        send(Reports.MOUSE,Reports.mouse(btn,dx,dy,wheel,boot));
    }
    void key(int code,int modifier){
        send(Reports.KEYS,Reports.key(code,modifier));
        send(Reports.KEYS,Reports.key(0,0));
    }
    void close(){
        if(closed) return;
        clearTimer();
        closed=true;
        if(proxy==null) return;
        if(remote!=null && buttons!=0) {
            try {proxy.sendReport(remote,Reports.MOUSE,Reports.mouse(0,0,0,0,boot));} catch(RuntimeException ignored){}
        }
        if(remote!=null) try {proxy.disconnect(remote);} catch(RuntimeException ignored){}
        if(requested) try {proxy.unregisterApp();} catch(RuntimeException ignored){}
        try {adapter.closeProfileProxy(HID_DEVICE,proxy);} catch(RuntimeException ignored){}
        remote=null;
    }
}
