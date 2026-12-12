package com.portraitstudio.camera;
import android.graphics.*;
final class Effects {
    static ColorMatrix matrix(String color){ColorMatrix cm=new ColorMatrix();
        switch(color){case "Natural":cm.setSaturation(.94f);break;case "Vivid":cm.setSaturation(1.22f);break;case "Mono":cm.setSaturation(0);break;case "Warm":cm.setScale(1.06f,1.01f,.94f,1);break;case "Midnight":cm.setSaturation(.88f);cm.postConcat(new ColorMatrix(new float[]{1.06f,0,0,0,0,0,1.02f,0,0,-3,0,0,1.04f,0,-8,0,0,0,1,0}));break;default:cm.setSaturation(.82f);cm.postConcat(new ColorMatrix(new float[]{1.04f,0,0,0,3,0,1,0,0,0,0,0,.94f,0,8,0,0,0,1,0}));}return cm;}
    static Bitmap render(Bitmap source,String color,String mode,float cx,float cy,float intensity){
        int w=source.getWidth(),h=source.getHeight();Bitmap base=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);ColorMatrix cm=matrix(color);
        p.setColorFilter(new ColorMatrixColorFilter(cm));new Canvas(base).drawBitmap(source,0,0,p);if(mode.equals("Off")||intensity==0)return base;
        int factor=mode.startsWith("Vintage")?45:32;int sw=Math.max(1,w/factor),sh=Math.max(1,h/factor);Bitmap small=Bitmap.createScaledBitmap(base,sw,sh,true);int[] a=new int[w],b=new int[sw*sh];small.getPixels(b,0,sw,0,0,sw,sh);
        float strength=mode.startsWith("Planar")?.48f:mode.startsWith("Sonnar")?.86f:.93f;strength*=intensity; if(mode.startsWith("Distagon"))strength*=.5f; float sy=mode.startsWith("Cinematic")?.77f:1.15f;
        for(int y=0;y<h;y++){base.getPixels(a,0,w,0,y,w,1);for(int x=0;x<w;x++){float dx=(x/(float)w-cx),dy=(y/(float)h-cy)/sy;float r=(float)Math.sqrt(dx*dx+dy*dy);float t=Math.max(0,Math.min(1,(r-.18f)/.32f));t=t*t*(3-2*t)*strength;int j=x,k=y*w+x;if(mode.startsWith("Biotar")){double angle=.8*t;int xx=(int)((cx+dx*Math.cos(angle)-dy*Math.sin(angle))*w),yy=(int)((cy+(dx*Math.sin(angle)+dy*Math.cos(angle))*sy)*h);xx=Math.max(0,Math.min(w-1,xx));yy=Math.max(0,Math.min(h-1,yy));k=yy*w+xx;}int c=a[j],d=b[Math.min(sh-1,(k/w)*sh/h)*sw+Math.min(sw-1,(k%w)*sw/w)];a[j]=Color.rgb(mix(Color.red(c),Color.red(d),t),mix(Color.green(c),Color.green(d),t),mix(Color.blue(c),Color.blue(d),t));}
        base.setPixels(a,0,w,0,y,w,1);}small.recycle();return base;
    }
    private static int mix(int a,int b,float t){return Math.round(a+(b-a)*t);}
}
