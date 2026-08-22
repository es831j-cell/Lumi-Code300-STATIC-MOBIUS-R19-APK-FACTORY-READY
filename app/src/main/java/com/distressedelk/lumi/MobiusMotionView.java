package com.distressedelk.lumi;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Lightweight state-driven animated Möbius energy overlay.
 * It sits over the existing Möbius artwork, so Lumi keeps her current visual identity
 * while gaining motion without a GIF/video decoder or a large battery tax.
 */
public final class MobiusMotionView extends View {
    public static final int IDLE=0, LISTENING=1, THINKING=2, SPEAKING=3, FAULT=4;

    private final Paint trail=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint core=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final PathMeasure measure=new PathMeasure();
    private final float[] pos=new float[2];
    private ValueAnimator clock;
    private float phase=0f;
    private int state=IDLE;

    public MobiusMotionView(Context c){
        super(c);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        trail.setStyle(Paint.Style.STROKE);
        trail.setStrokeCap(Paint.Cap.ROUND);
        core.setStyle(Paint.Style.FILL);
        startClock();
    }

    public void setLumiState(int next){
        if(state==next)return;
        state=next;
        invalidate();
    }

    private void startClock(){
        clock=ValueAnimator.ofFloat(0f,1f);
        clock.setDuration(9000L);
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a->{phase=(float)a.getAnimatedValue();invalidate();});
        clock.start();
    }

    @Override protected void onDetachedFromWindow(){
        if(clock!=null)clock.cancel();
        super.onDetachedFromWindow();
    }

    private float speedPhase(){
        float mul=1f;
        if(state==LISTENING)mul=1.65f;
        else if(state==THINKING)mul=2.1f;
        else if(state==SPEAKING)mul=2.7f;
        else if(state==FAULT)mul=1.25f;
        return (phase*mul)%1f;
    }

    private int energyColor(){
        // Cool blue-violet that matches Lumi's existing Möbius art.
        if(state==FAULT)return Color.argb(220,255,120,120);
        if(state==SPEAKING)return Color.argb(235,145,210,255);
        if(state==THINKING)return Color.argb(225,180,145,255);
        if(state==LISTENING)return Color.argb(225,110,210,255);
        return Color.argb(165,120,145,255);
    }

    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(), h=getHeight();
        if(w<=0||h<=0)return;

        float cx=w*.5f, cy=h*.48f;
        float rx=w*.31f, ry=Math.min(h*.16f,w*.14f);

        path.reset();
        // Smooth infinity/Möbius centerline using two cubic lobes.
        path.moveTo(cx,cy);
        path.cubicTo(cx-rx*.40f,cy-ry*1.7f,cx-rx,cy-ry*1.15f,cx-rx,cy);
        path.cubicTo(cx-rx,cy+ry*1.15f,cx-rx*.40f,cy+ry*1.7f,cx,cy);
        path.cubicTo(cx+rx*.40f,cy-ry*1.7f,cx+rx,cy-ry*1.15f,cx+rx,cy);
        path.cubicTo(cx+rx,cy+ry*1.15f,cx+rx*.40f,cy+ry*1.7f,cx,cy);

        measure.setPath(path,false);
        float len=measure.getLength();
        if(len<=0)return;

        int color=energyColor();
        float baseWidth=Math.max(2f,w*.0055f);
        float pulse=(float)(0.5+0.5*Math.sin(phase*Math.PI*2.0*(state==THINKING?2.0:1.0)));

        trail.setStrokeWidth(baseWidth*(state==SPEAKING?1.5f:1f));
        trail.setColor(Color.argb(state==IDLE?45:70,Color.red(color),Color.green(color),Color.blue(color)));
        trail.setShadowLayer(baseWidth*4f,0,0,color);
        c.drawPath(path,trail);

        float p=speedPhase();
        int points=state==SPEAKING?5:(state==THINKING?4:3);
        for(int i=0;i<points;i++){
            float q=(p+i/(float)points)%1f;
            measure.getPosTan(q*len,pos,null);
            float r=baseWidth*(2.4f + (state==LISTENING?pulse*.9f:state==THINKING?pulse*1.4f:.5f));
            core.setColor(color);
            core.setShadowLayer(r*3.5f,0,0,color);
            c.drawCircle(pos[0],pos[1],r,core);
        }

        // Gentle whole-strip breathing halo.
        Paint halo=new Paint(Paint.ANTI_ALIAS_FLAG);
        halo.setStyle(Paint.Style.STROKE);
        halo.setStrokeWidth(baseWidth*.75f);
        int alpha=(int)(18+22*pulse);
        halo.setColor(Color.argb(alpha,Color.red(color),Color.green(color),Color.blue(color)));
        halo.setMaskFilter(new BlurMaskFilter(baseWidth*5f,BlurMaskFilter.Blur.NORMAL));
        c.drawPath(path,halo);
    }
}
