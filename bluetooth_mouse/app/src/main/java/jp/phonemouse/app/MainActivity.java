package jp.phonemouse.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.Set;

public class MainActivity extends Activity {
    private BluetoothAdapter adapter;
    private BluetoothHidDevice hid;
    private BluetoothDevice host;
    private boolean registered, registering, requesting, closing;
    private int buttons;
    private boolean boot;
    private float sensitivity=1.2f;
    private TextView status, sensLabel;
    private Button start, pair, connect, disconnect, left, right;
    private Pad pad;
    private static final int BG=0xFF0D1521, PANEL=0xFF19283B, TEXT=0xFFF0F5FF,
        MUTED=0xFFB2C4DB, ACCENT=0xFF9CC6FF;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));return d;}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(TEXT);b.setBackground(shape(PANEL,16));return b;}
    private void add(LinearLayout parent,View v,int height){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));p.bottomMargin=dp(9);parent.addView(v,p);}
    private LinearLayout row(LinearLayout root){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);add(root,r,49);return r;}
    private void cell(LinearLayout r,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),0,dp(3),0);r.addView(v,p);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        BluetoothManager manager=getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(15),dp(12),dp(15),dp(12));
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,w)->{android.graphics.Insets in=w.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(15)+in.left,dp(12)+in.top,dp(15)+in.right,dp(12)+in.bottom);return w;});
        TextView title=label("Pocket Mouse",23,TEXT);title.setTypeface(null,Typeface.BOLD);add(root,title,-2);
        status=label("未接続",14,MUTED);add(root,status,-2);
        LinearLayout r=row(root);
        start=button("有効にする");pair=button("ペアリング");cell(r,start);cell(r,pair);
        start.setOnClickListener(v->activate());pair.setOnClickListener(v->discover());
        r=row(root);connect=button("接続先を選択");disconnect=button("切断");cell(r,connect);cell(r,disconnect);
        connect.setOnClickListener(v->choose());disconnect.setOnClickListener(v->disconnect());
        pad=new Pad();LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1);pp.bottomMargin=dp(10);root.addView(pad,pp);
        r=row(root);left=button("左クリック");right=button("右クリック");cell(r,left);cell(r,right);bindButton(left,1);bindButton(right,2);
        sensLabel=label("感度  1.2×",13,MUTED);add(root,sensLabel,-2);
        SeekBar sens=new SeekBar(this);sens.setMax(25);sens.setProgress(7);
        sens.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){sensitivity=(5+p)/10f;sensLabel.setText(String.format(java.util.Locale.JAPAN,"感度  %.1f×",sensitivity));}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });add(root,sens,36);setContentView(root);refresh(adapter==null?"Bluetooth非対応端末":"有効にして接続してください");
    }
    private boolean allowed(){return Build.VERSION.SDK_INT<31 || (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)==PackageManager.PERMISSION_GRANTED);}
    private void refresh(String s){
        status.setText(s);start.setEnabled(adapter!=null&&!registered&&!registering&&!requesting);pair.setEnabled(registered);connect.setEnabled(registered&&host==null);
        disconnect.setEnabled(host!=null);left.setEnabled(host!=null);right.setEnabled(host!=null);pad.invalidate();
    }
    private void activate(){
        if(adapter==null)return;
        if(!allowed()){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},11);return;}
        if(!adapter.isEnabled()){startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),12);return;}
        if(hid!=null){register();return;}
        requesting=true;refresh("Bluetooth HIDを準備中…");
        try{if(!adapter.getProfileProxy(this,listener,BluetoothProfile.HID_DEVICE)){requesting=false;refresh("HIDプロファイル非対応");}}
        catch(RuntimeException e){requesting=false;refresh("Bluetooth HIDを開始できません");}
        new Handler(Looper.getMainLooper()).postDelayed(()->{if(requesting&&!closing){requesting=false;refresh("HID応答なし：端末が非対応の可能性");}},8000);
    }
    @Override public void onRequestPermissionsResult(int request,String[] p,int[] g){super.onRequestPermissionsResult(request,p,g);if(request==11){if(allowed())activate();else refresh("付近のデバイス権限が必要です");}}
    @Override protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(r==12&&c==RESULT_OK)activate();}
    private final BluetoothProfile.ServiceListener listener=new BluetoothProfile.ServiceListener(){
        public void onServiceConnected(int p,BluetoothProfile proxy){runOnUiThread(()->{if(closing){adapter.closeProfileProxy(p,proxy);return;}requesting=false;hid=(BluetoothHidDevice)proxy;register();});}
        public void onServiceDisconnected(int p){runOnUiThread(()->{hid=null;host=null;requesting=false;registered=false;registering=false;buttons=0;if(!closing)refresh("HIDサービス切断");});}
    };
    private void register(){
        if(hid==null||registered||registering)return;
        try{
            BluetoothHidDeviceAppSdpSettings s=new BluetoothHidDeviceAppSdpSettings("Pocket Mouse","Touchpad mouse","Pocket Mouse",BluetoothHidDevice.SUBCLASS1_MOUSE,MouseReport.DESCRIPTOR);
            registering=true;refresh("マウスを登録中…");
            if(!hid.registerApp(s,null,null,getMainExecutor(),callback)){registering=false;refresh("HID登録失敗：端末やOSの対応を確認");}
        }catch(RuntimeException e){registering=false;refresh("HID登録失敗");}
    }
    private final BluetoothHidDevice.Callback callback=new BluetoothHidDevice.Callback(){
        @Override public void onAppStatusChanged(BluetoothDevice d,boolean active){if(closing)return;registering=false;registered=active;if(!active){host=null;buttons=0;}refresh(active?"接続先でBluetooth機器を追加してください":"HID登録解除：再度有効にしてください");}
        @Override public void onConnectionStateChanged(BluetoothDevice d,int state){
            if(closing)return;
            if(state==BluetoothProfile.STATE_CONNECTED){host=d;buttons=0;boot=false;refresh("接続済み： "+name(d));}
            else if(state==BluetoothProfile.STATE_DISCONNECTED){if(host==null||host.equals(d)){host=null;buttons=0;refresh("未接続：再接続できます");}}
            else if(state==BluetoothProfile.STATE_CONNECTING){refresh("接続中…");}
        }
        @Override public void onSetProtocol(BluetoothDevice d,byte protocol){boot=protocol==BluetoothHidDevice.PROTOCOL_BOOT_MODE;}
        @Override public void onGetReport(BluetoothDevice d,byte type,byte id,int size){
            if(hid==null)return;
            try{if(type==BluetoothHidDevice.REPORT_TYPE_INPUT && (id==MouseReport.ID||boot))hid.replyReport(d,type,id,boot?new byte[]{(byte)buttons,0,0}:MouseReport.pack(buttons,0,0,0));else hid.reportError(d,BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID);}catch(RuntimeException ignored){}
        }
        @Override public void onVirtualCableUnplug(BluetoothDevice d){if(host!=null&&host.equals(d)){host=null;buttons=0;refresh("接続解除");}}
    };
    private String name(BluetoothDevice d){try{String n=d.getName();return n==null?d.getAddress():n;}catch(RuntimeException e){return "Bluetooth機器";}}
    private void discover(){if(!registered)return;try{Intent i=new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,120);startActivityForResult(i,13);}catch(RuntimeException e){refresh("検出可能モードを開始できません");}}
    private void choose(){
        if(!registered||!allowed())return;
        try{Set<BluetoothDevice> set=adapter.getBondedDevices();ArrayList<BluetoothDevice> list=new ArrayList<>(set);if(list.isEmpty()){new AlertDialog.Builder(this).setMessage("先にペアリングを行ってください。").setPositiveButton("OK",null).show();return;}
            String[] names=new String[list.size()];for(int j=0;j<names.length;j++)names[j]=name(list.get(j));
            new AlertDialog.Builder(this).setTitle("接続先").setItems(names,(d,i)->{try{if(!hid.connect(list.get(i)))refresh("接続要求失敗");else refresh("接続中…");}catch(RuntimeException e){refresh("接続要求失敗");}}).setNegativeButton("キャンセル",null).show();
        }catch(RuntimeException e){refresh("ペアリング情報を取得できません");}
    }
    private void disconnect(){if(hid!=null&&host!=null){release();try{if(!hid.disconnect(host))refresh("切断要求に失敗");}catch(RuntimeException ignored){}}}
    private void report(int dx,int dy,int w){
        if(hid==null||host==null||!registered)return;
        try{do{int x=MouseReport.clamp(dx),y=MouseReport.clamp(dy),z=MouseReport.clamp(w);
            byte[] bytes=boot?new byte[]{(byte)buttons,(byte)x,(byte)y}:MouseReport.pack(buttons,x,y,z);
            if(!hid.sendReport(host,boot?0:MouseReport.ID,bytes))break;dx-=x;dy-=y;w-=z;
        }while(dx!=0||dy!=0||w!=0);}catch(RuntimeException e){refresh("送信に失敗：接続を確認");}
    }
    private void release(){buttons=0;report(0,0,0);}
    private void click(int mask){int old=buttons;buttons=old|mask;report(0,0,0);buttons=old;report(0,0,0);}
    private void bindButton(Button b,int mask){b.setOnTouchListener((v,e)->{switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:buttons|=mask;report(0,0,0);v.setPressed(true);return true;case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:buttons&=~mask;report(0,0,0);v.setPressed(false);return true;default:return true;}});}
    @Override protected void onPause(){release();super.onPause();}
    @Override protected void onDestroy(){closing=true;release();if(hid!=null){try{hid.unregisterApp();adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE,hid);}catch(RuntimeException ignored){}}super.onDestroy();}
    private class Pad extends View{
        final android.graphics.Paint paint=new android.graphics.Paint(3);
        float lastX,lastY,accX,accY,scroll,travel;long down;
        int maxFingers;boolean drag;
        Pad(){super(MainActivity.this);setBackground(shape(PANEL,25));setContentDescription("タッチパッド");setFocusable(true);}
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f;paint.setColor(0xFF38516E);paint.setStrokeWidth(dp(1));for(int i=dp(22);i<getWidth()-dp(12);i+=dp(22))for(int j=dp(22);j<getHeight()-dp(12);j+=dp(22))c.drawCircle(i,j,dp(1),paint);paint.setTextAlign(android.graphics.Paint.Align.CENTER);paint.setTextSize(dp(18));paint.setColor(host==null?MUTED:ACCENT);c.drawText(host==null?"未接続":"タッチパッド",x,y-dp(5),paint);paint.setTextSize(dp(12));c.drawText("1本指で移動 ・ 2本指でスクロール",x,y+dp(20),paint);c.drawText("長押しして移動でドラッグ",x,y+dp(40),paint);}
        private float axis(MotionEvent e,boolean x,int skip){float sum=0;int n=0;for(int i=0;i<e.getPointerCount();i++)if(i!=skip){sum+=x?e.getX(i):e.getY(i);n++;}return n==0?0:sum/n;}
        private void reset(MotionEvent e,int skip){lastX=axis(e,true,skip);lastY=axis(e,false,skip);accX=accY=scroll=0;}
        @Override public boolean onTouchEvent(MotionEvent e){if(host==null)return true;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:down=e.getEventTime();travel=0;maxFingers=1;drag=false;reset(e,-1);return true;
                case MotionEvent.ACTION_POINTER_DOWN:maxFingers=Math.max(maxFingers,e.getPointerCount());if(drag){buttons&=~1;report(0,0,0);drag=false;}reset(e,-1);return true;
                case MotionEvent.ACTION_POINTER_UP:reset(e,e.getActionIndex());return true;
                case MotionEvent.ACTION_MOVE:
                    float x=axis(e,true,-1),y=axis(e,false,-1),dx=x-lastX,dy=y-lastY;lastX=x;lastY=y;
                    float density=getResources().getDisplayMetrics().density;float distance=(float)Math.hypot(dx,dy)/density;
                    if(e.getPointerCount()==1&&maxFingers==1&&!drag&&travel<5&&e.getEventTime()-down>350){buttons|=1;report(0,0,0);drag=true;}
                    travel+=distance;
                    if(e.getPointerCount()>=2){scroll-=dy/density/16f;int w=(int)scroll;scroll-=w;if(w!=0)report(0,0,w);}
                    else if(maxFingers==1){accX+=dx/density*sensitivity*2;accY+=dy/density*sensitivity*2;int mx=(int)accX,my=(int)accY;accX-=mx;accY-=my;if(mx!=0||my!=0)report(mx,my,0);}
                    return true;
                case MotionEvent.ACTION_UP:
                    if(drag){buttons&=~1;report(0,0,0);}else if(travel<7&&e.getEventTime()-down<300){if(maxFingers==1)click(1);else if(maxFingers==2)click(2);}
                    drag=false;return true;
                case MotionEvent.ACTION_CANCEL:release();drag=false;return true;
                default:return true;
            }
        }
    }
}
