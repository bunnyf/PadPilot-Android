package com.appleneo.padpilot;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.os.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static android.bluetooth.BluetoothGatt.*;
import static android.bluetooth.BluetoothGattCharacteristic.*;

/** One foreground HOGP session. All GATT events and input are serialized on the UI looper. */
final class Ble {
    private final Pilot ui;
    final BluetoothAdapter adapter;
    private final Handler main;
    private BluetoothGattServer server;
    private BluetoothLeAdvertiser advertiser;
    private BluetoothDevice peer;
    private boolean closed, advertising, active, suspended, sending;
    private int buttons;
    private final BluetoothDevice target;
    private final AutoLink link;
    private boolean accepts(BluetoothDevice d){
        return (target==null||target.equals(d))&&(peer==null||peer.equals(d));
    }
    // Some compatibility layers wrap the same GATT attribute in a fresh object.
    // Prefer a stable service/instance handle and only use a report reference if unique.
    private final List<BluetoothGattCharacteristic> fields=new ArrayList<>();
    private BluetoothGattCharacteristic resolve(BluetoothGattCharacteristic given){
        for(BluetoothGattCharacteristic item:fields)if(item==given)return item;
        BluetoothGattDescriptor ref=given.getDescriptor(REF);
        for(BluetoothGattCharacteristic item:fields){
            if(!item.getUuid().equals(given.getUuid()))continue;
            if(!given.getUuid().equals(uuid(0x2a4d)))return item;
            if(ref!=null && ref.getValue()!=null && Arrays.equals(item.getDescriptor(REF).getValue(),ref.getValue()))return item;
            if(given.getInstanceId()>0 && item.getInstanceId()==given.getInstanceId())return item;
        }
        return given;
    }
    private byte mode=1, leds;
    private final ArrayDeque<BluetoothGattService> services=new ArrayDeque<>();
    private final Set<BluetoothGattCharacteristic> subscribed=new HashSet<>();
    private final ArrayDeque<Frame> queue=new ArrayDeque<>();
    private BluetoothGattCharacteristic keys, pointer, consumer, output, bootKeys, bootPointer, bootOutput, protocol, control, battery;
    private Runnable deadline;
    private static UUID uuid(int n){return new UUID(((long)n<<32)|0x1000L,0x800000805f9b34fbL);}
    private static final UUID CCC=uuid(0x2902), REF=uuid(0x2908);
    private static final int R=PERMISSION_READ_ENCRYPTED, W=PERMISSION_WRITE_ENCRYPTED;
    private static final int INPUT=PROPERTY_READ|PROPERTY_NOTIFY;
    private static final int OUTPUT=PROPERTY_READ|PROPERTY_WRITE|PROPERTY_WRITE_NO_RESPONSE;

    Ble(Pilot ui,BluetoothAdapter adapter,BluetoothDevice target){
        this.ui=ui;this.adapter=adapter;this.target=target;
        main=new Handler(ui.getMainLooper());
        link=new AutoLink(new PhoneActions.Timer(){
            public void schedule(Runnable r,int ms){main.postDelayed(r,ms);}
            public void remove(Runnable r){main.removeCallbacks(r);}
        },()->ui.useClassic(this,adapter,target!=null?target:peer));
    }
    private void post(Runnable work){
        main.post(()->{
            if(closed)return;
            try{work.run();}
            catch(RuntimeException|LinkageError e){fail("GATT: "+e.getClass().getSimpleName());}
        });
    }
    private void fail(String msg){
        if(closed)return;
        android.util.Log.i("PadPilot","BLE: "+msg);
        link.failed();
    }
    private void clearWatch(){if(deadline!=null)main.removeCallbacks(deadline);}
    void start(){
        if(closed)return;
        ui.step(1,"正在准备蓝牙键鼠…");
        // openGattServer can block until the system registration timeout.
        new Thread(()->{
            try{
                BluetoothManager manager=ui.getSystemService(BluetoothManager.class);
                BluetoothGattServer opened=manager==null?null:manager.openGattServer(ui,callbacks);
                main.post(()->{
                    if(closed){
                        if(opened!=null)try{opened.close();}catch(RuntimeException|LinkageError ignored){}
                        return;
                    }
                    server=opened;
                    if(server==null){fail("no GATT server");return;}
                    post(()->{buildServices();addNext();});
                });
            }catch(RuntimeException|LinkageError e){
                post(()->fail("open: "+e.getClass().getSimpleName()));
            }
        },"PadPilot-GATT").start();
    }
    private BluetoothGattService service(int id){
        BluetoothGattService s=new BluetoothGattService(uuid(id),BluetoothGattService.SERVICE_TYPE_PRIMARY);
        services.add(s);return s;
    }
    private BluetoothGattCharacteristic field(BluetoothGattService s,int id,int props,int perms,byte... value){
        BluetoothGattCharacteristic c=new BluetoothGattCharacteristic(uuid(id),props,perms);
        c.setValue(value);
        if((props&PROPERTY_NOTIFY)!=0)c.addDescriptor(new BluetoothGattDescriptor(CCC,R|W));
        fields.add(c);s.addCharacteristic(c);return c;
    }
    private BluetoothGattCharacteristic report(BluetoothGattService s,int id,int type){
        BluetoothGattCharacteristic c=field(s,0x2a4d,type==1?INPUT:OUTPUT,type==1?R:R|W);
        BluetoothGattDescriptor ref=new BluetoothGattDescriptor(REF,R);
        ref.setValue(new byte[]{(byte)id,(byte)type});
        c.addDescriptor(ref);return c;
    }
    private void buildServices(){
        BluetoothGattService hid=service(0x1812);
        field(hid,0x2a4a,PROPERTY_READ,R,new byte[]{0x11,1,0,2});
        field(hid,0x2a4b,PROPERTY_READ,R,Reports.SDP);
        control=field(hid,0x2a4c,PROPERTY_WRITE_NO_RESPONSE,W);
        protocol=field(hid,0x2a4e,PROPERTY_READ|PROPERTY_WRITE_NO_RESPONSE,R|W);
        keys=report(hid,Reports.KEYS,1);
        output=report(hid,Reports.KEYS,2);
        pointer=report(hid,Reports.MOUSE,1);
        bootKeys=field(hid,0x2a22,INPUT,R);
        bootOutput=field(hid,0x2a32,OUTPUT,R|W);
        bootPointer=field(hid,0x2a33,INPUT,R);
        // Optional. Keep all existing HID handles in order, and do not require
        // this subscription for the keyboard and pointer to become ready.
        consumer=report(hid,Reports.CONSUMER,1);
        battery=field(service(0x180f),0x2a19,INPUT,R);
        BluetoothGattService info=service(0x180a);
        field(info,0x2a29,PROPERTY_READ,R,"PadPilot".getBytes(StandardCharsets.UTF_8));
        // Local prototype, no assigned company ID.
        field(info,0x2a50,PROPERTY_READ,R,new byte[]{1,-1,-1,1,0,1,0});
    }
    private void addNext(){
        if(services.isEmpty()){advertise();return;}
        if(!server.addService(services.peek()))fail("service rejected");
    }
    private void advertise(){
        ui.step(2,"正在准备蓝牙键鼠…");
        advertiser=adapter.getBluetoothLeAdvertiser();
        if(advertiser==null){fail("no advertiser");return;}
        String name=adapter.getName();
        int bytes=name==null?0:name.getBytes(StandardCharsets.UTF_8).length;
        // Flags (3), two 16-bit UUIDs (6) and a name header (2) leave 20 bytes.
        boolean primary=bytes>0&&bytes<=20;
        AdvertiseData data=new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(uuid(0x1812)))
            .addServiceUuid(new ParcelUuid(uuid(0x180f))).setIncludeDeviceName(primary).build();
        AdvertiseData scan=new AdvertiseData.Builder().setIncludeDeviceName(!primary&&bytes>0&&bytes<=29).build();
        AdvertiseSettings.Builder settings=new AdvertiseSettings.Builder().setConnectable(true)
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY);
        if(Build.VERSION.SDK_INT>=34)settings.setDiscoverable(true);
        advertiser.startAdvertising(settings.build(),data,scan,ad);
    }
    private void stopAdvertising(){
        if(advertiser!=null)try{advertiser.stopAdvertising(ad);}catch(RuntimeException|LinkageError ignored){}
    }
    private final AdvertiseCallback ad=new AdvertiseCallback(){
        @Override public void onStartFailure(int code){
            post(()->fail("advertising failed "+code));
        }
        @Override public void onStartSuccess(AdvertiseSettings s){
            // Legacy advertising callbacks are delivered on Android's main looper.
            if(closed){stopAdvertising();return;}
            post(()->{
                advertising=true;
                link.advertising(target!=null);
                android.util.Log.i("PadPilot","BLE advertising, waiting for keyboard and mouse");
                ui.waitForDevice(adapter,target);
                update();
            });
        }
    };
    private BluetoothGattCharacteristic keyboard(){return mode==1?keys:bootKeys;}
    private BluetoothGattCharacteristic mouseInput(){return mode==1?pointer:bootPointer;}
    private void update(){
        if(!advertising||peer==null)return;
        boolean k=subscribed.contains(keyboard()),m=subscribed.contains(mouseInput());
        if(link.inputs(k,m,suspended)){
            active=true;
            stopAdvertising();
            ui.connected(peer);
        }
        if(!closed&&active)ui.note(suspended?"目标设备已暂停输入，请唤醒目标设备。":"轻点选择，长按拖动，双指上下滚动。");
    }
    private byte[] value(BluetoothGattCharacteristic c){
        if(c==protocol)return new byte[]{mode};
        if(c==keys||c==bootKeys)return Reports.key(0,0);
        if(c==consumer)return Reports.consumer(0);
        if(c==pointer||c==bootPointer)return Reports.mouse(buttons,0,0,0,c==bootPointer);
        if(c==output||c==bootOutput)return new byte[]{leds};
        if(c==battery){
            int n=ui.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            return new byte[]{(byte)Math.max(0,Math.min(100,n))};
        }
        return c.getValue();
    }
    private void reply(BluetoothDevice d,int id,int status,int offset,byte[] body){
        if(!server.sendResponse(d,id,status,offset,body)&&d.equals(peer))fail("GATT response failed");
    }
    private void read(BluetoothDevice d,int id,int offset,byte[] bytes){
        if(!accepts(d)||bytes==null){reply(d,id,GATT_READ_NOT_PERMITTED,0,null);return;}
        if(offset<0||offset>bytes.length){reply(d,id,GATT_INVALID_OFFSET,0,null);return;}
        reply(d,id,GATT_SUCCESS,offset,Arrays.copyOfRange(bytes,offset,bytes.length));
    }
    private void write(BluetoothDevice d,int id,BluetoothGattCharacteristic c,BluetoothGattDescriptor desc,
                       boolean prepared,boolean respond,int offset,byte[] data){
        int result=GATT_SUCCESS;
        c=resolve(c);
        if(!accepts(d))result=GATT_WRITE_NOT_PERMITTED;
        else if(prepared)result=GATT_REQUEST_NOT_SUPPORTED;
        else if(offset!=0)result=GATT_INVALID_OFFSET;
        else if(data==null||data.length!=(desc==null?1:2))result=GATT_INVALID_ATTRIBUTE_LENGTH;
        else if(desc!=null){
            if(!CCC.equals(desc.getUuid())||data[1]!=0||(data[0]!=0&&data[0]!=1))result=GATT_REQUEST_NOT_SUPPORTED;
            else if(data[0]==1){
                if(c==keys||c==pointer||c==bootKeys||c==bootPointer||c==consumer){
                    peer=d;
                }
                subscribed.add(c);
            }else if(subscribed.remove(c)){
                if(c==keyboard()||c==mouseInput())ui.cancelMacro();
                if(c==consumer)queue.removeIf(f->f.c==consumer);
            }
        }else if(c==output||c==bootOutput)leds=data[0];
        else if((c==control||c==protocol)&&(data[0]==0||data[0]==1)){
            if(c==control?data[0]==0:mode!=data[0])ui.cancelMacro();
            if(c==control)suspended=data[0]==0;else mode=data[0];
            queue.clear();buttons=0;
        }else result=GATT_WRITE_NOT_PERMITTED;
        if(result==GATT_SUCCESS&&c!=battery)link.hidRequest();
        if(respond)reply(d,id,result,0,null);
        if(!closed&&result==GATT_SUCCESS&&(desc!=null||c==control||c==protocol))update();
    }
    private final BluetoothGattServerCallback callbacks=new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int status,BluetoothGattService service){
            post(()->{
                if(status!=GATT_SUCCESS||services.isEmpty()||!services.peek().getUuid().equals(service.getUuid())){
                    fail("service registration failed "+status);return;
                }
                services.remove();addNext();
            });
        }
        @Override public void onConnectionStateChange(BluetoothDevice d,int status,int state){
            post(()->{
                // A GATT connection alone does not identify a keyboard/mouse host.
                if(!d.equals(peer))return;
                if(state==BluetoothProfile.STATE_DISCONNECTED||status!=GATT_SUCCESS){
                    if(active){fail("host disconnected");return;}
                    peer=null;subscribed.clear();buttons=0;leds=0;mode=1;suspended=false;
                }
            });
        }
        @Override public void onCharacteristicReadRequest(BluetoothDevice d,int id,int offset,BluetoothGattCharacteristic c){
            post(()->{
                if(accepts(d)&&c.getUuid().equals(uuid(0x2a4b)))link.hidRequest();
                read(d,id,offset,value(resolve(c)));
            });
        }
        @Override public void onDescriptorReadRequest(BluetoothDevice d,int id,int offset,BluetoothGattDescriptor desc){
            post(()->{
                BluetoothGattCharacteristic c=resolve(desc.getCharacteristic());
                BluetoothGattDescriptor original=c.getDescriptor(desc.getUuid());
                if(accepts(d)&&REF.equals(desc.getUuid()))link.hidRequest();
                read(d,id,offset,CCC.equals(desc.getUuid())?
                    new byte[]{(byte)(subscribed.contains(c)?1:0),0}:original==null?desc.getValue():original.getValue());
            });
        }
        @Override public void onCharacteristicWriteRequest(BluetoothDevice d,int id,BluetoothGattCharacteristic c,
                boolean prepared,boolean respond,int offset,byte[] data){
            post(()->write(d,id,c,null,prepared,respond,offset,data));
        }
        @Override public void onDescriptorWriteRequest(BluetoothDevice d,int id,BluetoothGattDescriptor desc,
                boolean prepared,boolean respond,int offset,byte[] data){
            post(()->write(d,id,desc.getCharacteristic(),desc,prepared,respond,offset,data));
        }
        @Override public void onExecuteWrite(BluetoothDevice d,int id,boolean execute){
            post(()->reply(d,id,GATT_REQUEST_NOT_SUPPORTED,0,null));
        }
        @Override public void onNotificationSent(BluetoothDevice d,int status){
            post(()->{
                if(!d.equals(peer)||!sending)return;
                clearWatch();sending=false;
                if(status!=GATT_SUCCESS){fail("notification failed "+status);return;}
                pump();
            });
        }
    };
    private static final class Frame{
        final BluetoothGattCharacteristic c;final byte[] data;
        Frame(BluetoothGattCharacteristic c,byte[] data){this.c=c;this.data=data;}
    }
    // Clear queued down/move frames on stop while preserving a neutral state after
    // any notification already handed off to the Bluetooth stack.
    void stopQueuedInput(){
        if(closed||!active||queue.isEmpty())return;
        queue.clear();
        buttons=0;
        if(enabled(keyboard()))queue.add(new Frame(keyboard(),Reports.key(0,0)));
        if(enabled(mouseInput()))queue.add(new Frame(mouseInput(),Reports.mouse(0,0,0,0,mode==0)));
        if(mode==1 && enabled(consumer))queue.add(new Frame(consumer,Reports.consumer(0)));
        pump();
    }
    boolean supports(Macro macro){return macro.available(enabled(mouseInput()),enabled(keyboard()));}
    private boolean enabled(BluetoothGattCharacteristic c){
        return !closed&&active&&!suspended&&subscribed.contains(c);
    }
    // Never queue an input until the peer has explicitly subscribed. Keep press/release ordered.
    void key(int code,int modifier){
        BluetoothGattCharacteristic c=keyboard();
        if(!enabled(c)||code<0||code>0x73||(code==0&&modifier==0))return;
        queue.add(new Frame(c,Reports.key(code,modifier)));queue.add(new Frame(c,Reports.key(0,0)));pump();
    }
    boolean consumer(int mask){
        if(mode!=1 || !enabled(consumer))return false;
        queue.add(new Frame(consumer,Reports.consumer(mask)));
        queue.add(new Frame(consumer,Reports.consumer(0)));
        pump();
        return true;
    }
    boolean bootMouse(){return mode==0;}
    void mouse(int b,int dx,int dy,int scroll){
        BluetoothGattCharacteristic c=mouseInput();
        if(!enabled(c))return;
        if(queue.size()>=3 && buttons==b){
            Frame tail=queue.peekLast();
            if(tail.c==c && Reports.mergeMotion(tail.data,b,dx,dy,scroll))return;
        }
        buttons=b;queue.add(new Frame(c,Reports.mouse(b,dx,dy,scroll,mode==0)));pump();
    }
    private void pump(){
        if(queue.size()>64){fail("queue full");return;}
        if(sending)return;
        while(!queue.isEmpty()){
            Frame f=queue.remove();
            if(!enabled(f.c))continue;
            try{
                sending=true;deadline=()->fail("notification timed out");
                main.postDelayed(deadline,12000);
                boolean accepted;
                if(Build.VERSION.SDK_INT>=33)accepted=server.notifyCharacteristicChanged(peer,f.c,false,f.data)==0;
                else {f.c.setValue(f.data);accepted=server.notifyCharacteristicChanged(peer,f.c,false);}
                if(!accepted)fail("notification rejected");
            }catch(RuntimeException|LinkageError e){fail("send: "+e.getClass().getSimpleName());}
            return;
        }
    }
    void close(){
        if(closed)return;
        closed=true;link.close();clearWatch();queue.clear();subscribed.clear();
        stopAdvertising();
        if(server!=null){
            if(peer!=null)try{server.cancelConnection(peer);}catch(RuntimeException|LinkageError ignored){}
            try{server.close();}catch(RuntimeException|LinkageError ignored){}
        }
        peer=null;
    }
}
