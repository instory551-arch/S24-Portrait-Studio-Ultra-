package com.portraitstudio.camera;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import android.provider.MediaStore;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.OutputStream;
import java.util.*;

public class MainActivity extends Activity {
    private TextureView preview;
    private ImageView result;
    private TextView status;
    private Button shutter, flip, save, back;
    private Spinner color, bokeh, zoom, iso, speed, flash;
    private SeekBar aperture; private TextView apertureLabel; private boolean highRes=true; private int blurStrength=65; private LinearLayout pro; private Button resolution; private boolean reviewing=false;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader reader;
    private HandlerThread thread;
    private Handler worker;
    private CameraCharacteristics info;
    private Surface previewSurface;
    private boolean front=false, active=false, busy=false, opening=false;
    private int generation=0;
    private Bitmap edited;
    private String selectedColor="Natural", selectedBokeh="Off";
    private float centerX=.5f, centerY=.45f;
    private final String[] colors={"Natural","Vivid","Cinematic","Mono","Midnight","Warm"};
    private final String[] bokehs={"Off","Biotar-inspired swirl","Sonnar-inspired soft","Planar-inspired subtle","Cinematic oval","Distagon-inspired wide","Vintage soft"};
    private final String[] zooms={"1x","2x","3x"};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff101010); getWindow().setNavigationBarColor(0xff101010);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(0xff101010); root.setPadding(dp(8),dp(2),dp(8),dp(2));
        LinearLayout header=new LinearLayout(this); TextView title=new TextView(this); title.setText("PORTRAIT STUDIO • ULTRA"); title.setTextColor(0xffd9bf88); title.setTextSize(16); title.setGravity(Gravity.CENTER_VERTICAL); header.addView(title,new LinearLayout.LayoutParams(0,dp(34),1)); resolution=button("MAX",header); resolution.setOnClickListener(v->{if(!busy&&!reviewing){highRes=!highRes;resolution.setText(highRes?"MAX":"12MP");closeCamera();openCamera();}}); root.addView(header);
        status=new TextView(this); status.setTextColor(0xffc9c9c9); status.setTextSize(11); status.setText("Opening camera…"); root.addView(status);
        FrameLayout frame=new FrameLayout(this); preview=new TextureView(this); result=new ImageView(this); result.setScaleType(ImageView.ScaleType.FIT_CENTER); result.setVisibility(View.GONE);
        frame.addView(preview,new FrameLayout.LayoutParams(-1,-1)); frame.addView(result,new FrameLayout.LayoutParams(-1,-1)); root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        color=spinner(colors); bokeh=spinner(bokehs); zoom=spinner(zooms); flash=spinner(new String[]{"Flash off","Flash on","Auto flash"});
        LinearLayout lenses=new LinearLayout(this); lenses.addView(zoom,new LinearLayout.LayoutParams(0,dp(34),1)); lenses.addView(flash,new LinearLayout.LayoutParams(0,dp(34),1)); root.addView(lenses);
        LinearLayout modes=new LinearLayout(this); modes.addView(color,new LinearLayout.LayoutParams(0,dp(34),1)); modes.addView(bokeh,new LinearLayout.LayoutParams(0,dp(34),1)); root.addView(modes);
        apertureLabel=new TextView(this); apertureLabel.setTextColor(0xffd9bf88); apertureLabel.setText("Bokeh intensity • 65%"); root.addView(apertureLabel); aperture=new SeekBar(this); aperture.setMax(100); aperture.setProgress(65); aperture.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffd9bf88)); root.addView(aperture,new LinearLayout.LayoutParams(-1,dp(24))); aperture.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){} public void onProgressChanged(SeekBar b,int n,boolean u){blurStrength=n;apertureLabel.setText("Bokeh intensity • "+n+"%");}});
        LinearLayout modeBar=new LinearLayout(this); Button photo=button("PHOTO",modeBar), portrait=button("PORTRAIT",modeBar), midnight=button("MIDNIGHT",modeBar), proButton=button("PRO",modeBar); root.addView(modeBar);
        pro=new LinearLayout(this); iso=spinner(new String[]{"ISO Auto","ISO 100","ISO 200","ISO 400","ISO 800"}); speed=spinner(new String[]{"Shutter Auto","1/30","1/60","1/125","1/250","1/1000"}); pro.addView(iso,new LinearLayout.LayoutParams(0,dp(34),1));pro.addView(speed,new LinearLayout.LayoutParams(0,dp(34),1));root.addView(pro);pro.setVisibility(View.GONE);
        photo.setOnClickListener(v->{bokeh.setSelection(0);pro.setVisibility(View.GONE);iso.setSelection(0);speed.setSelection(0);});portrait.setOnClickListener(v->{bokeh.setSelection(2);pro.setVisibility(View.GONE);});midnight.setOnClickListener(v->{color.setSelection(4);flash.setSelection(1);bokeh.setSelection(0);});proButton.setOnClickListener(v->pro.setVisibility(pro.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        LinearLayout bar=new LinearLayout(this); flip=button("FLIP",bar); shutter=button("●",bar); shutter.setTextSize(32); android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);circle.setColor(0xffeeeeee);circle.setStroke(dp(3),0xffb7a17a);shutter.setBackground(circle);shutter.setTextColor(0xff222222);shutter.setLayoutParams(new LinearLayout.LayoutParams(dp(60),dp(60))); save=button("SAVE",bar); back=button("BACK",bar); root.addView(bar); setContentView(root);
        color.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){Paint paint=new Paint();paint.setColorFilter(new ColorMatrixColorFilter(Effects.matrix(colors[pos])));preview.setLayerType(View.LAYER_TYPE_HARDWARE,paint);}});
        AdapterView.OnItemSelectedListener controls=new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){updatePreview();}};iso.setOnItemSelectedListener(controls);speed.setOnItemSelectedListener(controls);flash.setOnItemSelectedListener(controls);
        save.setEnabled(false); back.setEnabled(false); shutter.setEnabled(false);
        shutter.setOnClickListener(v->capture()); flip.setOnClickListener(v->{if(!busy&&!reviewing){front=!front; closeCamera(); openCamera();}});
        back.setOnClickListener(v->{reviewing=false;result.setVisibility(View.GONE); preview.setVisibility(View.VISIBLE); save.setEnabled(false); back.setEnabled(false); shutter.setEnabled(session!=null); flip.setEnabled(true); status.setText("Ready");});
        save.setOnClickListener(v->savePhoto());
        zoom.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){} public void onItemSelected(AdapterView<?> p, View v,int pos,long id){updatePreview();}});
        preview.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){centerX=e.getX()/v.getWidth(); centerY=e.getY()/v.getHeight(); status.setText("Bokeh center selected");return true;}return true;});
        preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){openCamera();}public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}public boolean onSurfaceTextureDestroyed(SurfaceTexture s){closeCamera();return true;}public void onSurfaceTextureUpdated(SurfaceTexture s){}});
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private Spinner spinner(String[] a){Spinner s=new Spinner(this); ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,a);s.setAdapter(ad);return s;}
    private Button button(String t,LinearLayout bar){Button b=new Button(this);b.setText(t);b.setTextColor(0xffd9bf88);b.setTextSize(12);b.setMinimumHeight(dp(34));b.setMinHeight(dp(34));b.setAllCaps(false);b.setMinWidth(0);b.setPadding(0,0,0,0);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xff222222);bg.setCornerRadius(dp(18));b.setBackground(bg);bar.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;}
    @Override protected void onResume(){super.onResume();active=true;thread=new HandlerThread("camera-worker");thread.start();worker=new Handler(thread.getLooper());if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},1);}else if(preview.isAvailable())openCamera();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)openCamera();else status.setText("Camera permission required");}
    @Override protected void onPause(){active=false;closeCamera();if(thread!=null){thread.quitSafely();thread=null;worker=null;}super.onPause();}
    private void message(String s){runOnUiThread(()->status.setText(s));}
    private void openCamera(){
        if(!active||opening||camera!=null||!preview.isAvailable()||worker==null||checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return;
        final int token=++generation;opening=true;shutter.setEnabled(false);
        try{
            CameraManager mgr=(CameraManager)getSystemService(CAMERA_SERVICE);String chosen=null;
            for(String id:mgr.getCameraIdList()){CameraCharacteristics c=mgr.getCameraCharacteristics(id);Integer facing=c.get(CameraCharacteristics.LENS_FACING);if(facing!=null&&facing==(front?CameraCharacteristics.LENS_FACING_FRONT:CameraCharacteristics.LENS_FACING_BACK)){chosen=id;info=c;break;}}
            if(chosen==null)throw new IllegalStateException("Camera unavailable");
            android.hardware.camera2.params.StreamConfigurationMap map=info.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size[] jpeg=map.getOutputSizes(ImageFormat.JPEG);Size photo=jpeg[0];long best=0;for(Size s:jpeg){long n=(long)s.getWidth()*s.getHeight();if(n<=(highRes?52000000:13000000)&&n>best){best=n;photo=s;}}
            Size[] ps=map.getOutputSizes(SurfaceTexture.class);Size pv=ps[0];double score=1e20;double ratio=(double)photo.getWidth()/photo.getHeight();for(Size s:ps){double v=Math.abs((double)s.getWidth()/s.getHeight()-ratio)*100000+Math.abs(s.getWidth()-1280);if(v<score){score=v;pv=s;}}
            SurfaceTexture texture=preview.getSurfaceTexture();texture.setDefaultBufferSize(pv.getWidth(),pv.getHeight());previewSurface=new Surface(texture);
            resolution.setText(String.format(java.util.Locale.US,"%.0fMP",photo.getWidth()*(double)photo.getHeight()/1000000));reader=ImageReader.newInstance(photo.getWidth(),photo.getHeight(),ImageFormat.JPEG,2);reader.setOnImageAvailableListener(r->receive(r,token),worker);
            mgr.openCamera(chosen,new CameraDevice.StateCallback(){public void onOpened(CameraDevice d){runOnUiThread(()->{if(!active||token!=generation){d.close();return;}opening=false;camera=d;startSession(token);});}public void onDisconnected(CameraDevice d){d.close();runOnUiThread(()->{if(token==generation){closeCamera();status.setText("Camera disconnected");}});}public void onError(CameraDevice d,int e){d.close();runOnUiThread(()->{if(token==generation){closeCamera();status.setText("Camera error "+e);}});}},worker);
        }catch(Exception e){closeCamera();message("Camera: "+e.getMessage());}
    }
    private void startSession(int token){try{camera.createCaptureSession(Arrays.asList(previewSurface,reader.getSurface()),new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){runOnUiThread(()->{if(token!=generation||camera==null){s.close();return;}session=s;updatePreview();shutter.setEnabled(true);status.setText("Ready • live colour / bokeh after capture");});}public void onConfigureFailed(CameraCaptureSession s){message("Camera configuration failed");}},worker);}catch(Exception e){message(e.getMessage());}}
    private void applySettings(CaptureRequest.Builder b){b.set(CaptureRequest.CONTROL_MODE,CameraMetadata.CONTROL_MODE_AUTO);Boolean hasFlash=info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);if(Boolean.TRUE.equals(hasFlash)){int f=flash.getSelectedItemPosition();b.set(CaptureRequest.CONTROL_AE_MODE,f==1?CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH:f==2?CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH:CaptureRequest.CONTROL_AE_MODE_ON);}
        int[] caps=info.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);boolean manual=false;if(caps!=null)for(int c:caps)if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)manual=true;
        if(manual&&iso.getSelectedItemPosition()>0&&speed.getSelectedItemPosition()>0){android.util.Range<Integer> ir=info.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);android.util.Range<Long> er=info.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);if(ir!=null&&er!=null){int[] iv={100,100,200,400,800};long[] ev={33333333,33333333,16666667,8000000,4000000,1000000};b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);b.set(CaptureRequest.SENSOR_SENSITIVITY,ir.clamp(iv[iso.getSelectedItemPosition()]));b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,er.clamp(ev[speed.getSelectedItemPosition()]));}}
        int[] modes=info.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);if(modes!=null)for(int m:modes)if(m==CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE){b.set(CaptureRequest.CONTROL_AF_MODE,m);break;}
        Rect a=info.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);Float max=info.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);float z=Math.min(zoom.getSelectedItemPosition()+1,max==null?1:max);if(a!=null){int w=(int)(a.width()/z),h=(int)(a.height()/z);int x=a.centerX()-w/2,y=a.centerY()-h/2;b.set(CaptureRequest.SCALER_CROP_REGION,new Rect(x,y,x+w,y+h));}}
    private void updatePreview(){if(camera==null||session==null)return;try{CaptureRequest.Builder b=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);b.addTarget(previewSurface);applySettings(b);session.setRepeatingRequest(b.build(),null,worker);}catch(Exception e){message("Preview: "+e.getMessage());}}
    private void capture(){if(camera==null||session==null||busy||reviewing)return;busy=true;shutter.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);shutter.setEnabled(false);flip.setEnabled(false);selectedColor=(String)color.getSelectedItem();selectedBokeh=(String)bokeh.getSelectedItem();status.setText("Capturing…");try{CaptureRequest.Builder b=camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);b.addTarget(reader.getSurface());applySettings(b);Integer sensor=info.get(CameraCharacteristics.SENSOR_ORIENTATION);b.set(CaptureRequest.JPEG_ORIENTATION,sensor==null?90:sensor);b.set(CaptureRequest.JPEG_QUALITY,(byte)95);session.capture(b.build(),new CameraCaptureSession.CaptureCallback(){@Override public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure f){runOnUiThread(()->failed("Capture failed"));}},worker);final int token=generation;new Handler(Looper.getMainLooper()).postDelayed(()->{if(busy&&token==generation)failed("Capture timed out; try again");},12000);}catch(Exception e){failed(e.getMessage());}}
    private void failed(String s){busy=false;shutter.setEnabled(session!=null);flip.setEnabled(true);status.setText(s);}
    private void receive(ImageReader r,int token){try(Image im=r.acquireNextImage()){if(im==null)return;java.nio.ByteBuffer buf=im.getPlanes()[0].getBuffer();byte[] data=new byte[buf.remaining()];buf.get(data);saveOriginal(data);BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=1;Bitmap src=BitmapFactory.decodeByteArray(data,0,data.length,o);if(src==null)throw new IllegalStateException("Photo decode failed");android.media.ExifInterface exif=new android.media.ExifInterface(new java.io.ByteArrayInputStream(data));int orient=exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);Matrix m=new Matrix();if(orient==6)m.postRotate(90);else if(orient==3)m.postRotate(180);else if(orient==8)m.postRotate(270);if(!m.isIdentity())src=Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);Bitmap output=Effects.render(src,selectedColor,selectedBokeh,centerX,centerY,blurStrength/100f);if(src!=output)src.recycle();runOnUiThread(()->{if(token!=generation||!active){output.recycle();return;}if(edited!=null&&edited!=output)edited.recycle();edited=output;reviewing=true;result.setImageBitmap(edited);result.setVisibility(View.VISIBLE);preview.setVisibility(View.INVISIBLE);busy=false;save.setEnabled(true);back.setEnabled(true);status.setText("Review");savePhoto();});}catch(Exception e){runOnUiThread(()->{if(token==generation)failed("Photo: "+e.getMessage());});}}
    private void saveOriginal(byte[] data) throws Exception {ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,"Original_"+System.currentTimeMillis()+".jpg");v.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");v.put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/PortraitStudio");v.put(MediaStore.Images.Media.IS_PENDING,1);android.net.Uri u=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);if(u==null)throw new java.io.IOException("Gallery unavailable");try{try(OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new java.io.IOException("Gallery stream unavailable");out.write(data);}v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(u,v,null,null);}catch(Exception e){getContentResolver().delete(u,null,null);throw e;}}
    private void savePhoto(){if(edited==null)return;try{ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,"PortraitStudio_"+System.currentTimeMillis()+".jpg");v.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");v.put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/PortraitStudio");v.put(MediaStore.Images.Media.IS_PENDING,1);android.net.Uri u=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);if(u==null)throw new IllegalStateException("Gallery unavailable");try{try(OutputStream out=getContentResolver().openOutputStream(u)){if(out==null||!edited.compress(Bitmap.CompressFormat.JPEG,100,out))throw new java.io.IOException("Save failed");}v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(u,v,null,null);}catch(Exception e){getContentResolver().delete(u,null,null);throw e;}save.setEnabled(false);status.setText("Saved to Gallery / PortraitStudio");}catch(Exception e){status.setText("Save: "+e.getMessage());}}
    private void closeCamera(){generation++;opening=false;busy=false;if(session!=null){session.close();session=null;}if(camera!=null){camera.close();camera=null;}if(reader!=null){reader.close();reader=null;}if(previewSurface!=null){previewSurface.release();previewSurface=null;}}
}
