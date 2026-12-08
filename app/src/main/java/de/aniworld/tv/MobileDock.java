package de.aniworld.tv;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.StateListDrawable;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

/** One navigation capsule expands upward, then separates into edge controls while reading. */
final class MobileDock extends ViewGroup {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF rect=new RectF();
    private final Path clip=new Path();
    private final ImageButton home,back,forward;
    private float progress;
    private boolean compact;
    private ValueAnimator animator;
    private Bitmap backdrop;
    MobileDock(Context context,Runnable goHome,Runnable goBack,Runnable goForward){
        super(context);setWillNotDraw(false);setClipChildren(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        home=icon(context,GlassUi.HOME_FILLED,"Startseite",goHome);
        back=icon(context,GlassUi.BACK,"Zurück",goBack);
        forward=icon(context,GlassUi.FORWARD,"Vorwärts",goForward);
        addView(home);addView(back);addView(forward);
        setNavigation(false,false,false);
    }
    void setNavigation(boolean available,boolean canBack,boolean canForward){home.setEnabled(available);back.setEnabled(available&&canBack);forward.setEnabled(available&&canForward);}
    boolean isCompact(){return compact;}
    void setCompact(boolean value,boolean animate){
        if(compact==value&&animate)return;
        if(compact==value&&animator==null&&Math.abs(progress-(value?1:0))<.001f)return;
        compact=value;
        if(animator!=null){animator.cancel();animator=null;}
        float target=value?1:0;
        if(!animate||!isAttachedToWindow()||(android.os.Build.VERSION.SDK_INT>=26&&!ValueAnimator.areAnimatorsEnabled())) {progress=target;place();invalidate();return;}
        animator=ValueAnimator.ofFloat(progress,target);animator.setDuration(240);
        animator.setInterpolator(new PathInterpolator(.2f,.75f,.2f,1));
        animator.addUpdateListener(a->{progress=(float)a.getAnimatedValue();place();invalidate();});
        animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){animator=null;}});animator.start();
    }
    void setBackdrop(Bitmap bitmap){backdrop=bitmap;invalidate();}
    private ImageButton icon(Context c,int kind,String label,Runnable click){
        ImageButton b=new ImageButton(c);b.setImageDrawable(GlassUi.glyph(kind));b.setContentDescription(label);b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad=dp(15);b.setPadding(pad,pad,pad,pad);b.setFocusable(true);b.setClickable(true);
        StateListDrawable background=new StateListDrawable();
        android.graphics.drawable.GradientDrawable focused=GlassUi.rounded(c,0x337f91cf,28);focused.setStroke(dp(2),0xffdce2ff);
        background.addState(new int[]{android.R.attr.state_focused},focused);background.addState(new int[]{android.R.attr.state_pressed},GlassUi.rounded(c,0x448fa2ff,28));background.addState(new int[0],GlassUi.rounded(c,Color.TRANSPARENT,28));b.setBackground(background);
        b.setImageTintList(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{0x668d98b0,0xfffcfcff}));
        if(android.os.Build.VERSION.SDK_INT>=26)b.setTooltipText(label);
        b.setOnClickListener(v->click.run());return b;
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){setMeasuredDimension(MeasureSpec.getSize(widthSpec),resolveSize(dp(84),heightSpec));place();}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){place();}
    private float mix(float a,float b){return a+(b-a)*progress;}
    private void place(){
        int w=getMeasuredWidth();if(w==0)return;
        float left=dp(16),right=w-dp(16),top=dp(10),size=dp(56);
        float homeWidth=mix(dp(82),size),homeX=mix(left+dp(6),left);
        layout(home,homeX,top,homeWidth,size);
        float expandedBack=(left+dp(88))+(right-left-dp(88))*.35f;
        float expandedForward=(left+dp(88))+(right-left-dp(88))*.78f;
        layout(back,mix(expandedBack,right-dp(84))-size/2,top,size,size);
        layout(forward,mix(expandedForward,right-dp(28))-size/2,top,size,size);
    }
    private void layout(View child,float x,float y,float width,float height){int w=Math.round(width),h=Math.round(height);child.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));child.layout(Math.round(x),Math.round(y),Math.round(x)+w,Math.round(y)+h);}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);float left=dp(16),right=getWidth()-dp(16),top=dp(6),bottom=dp(70);
        paint.setShader(new LinearGradient(0,0,0,getHeight(),new int[]{0,0x0c101827,0x68101827},null,Shader.TileMode.CLAMP));paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);canvas.drawRect(0,0,getWidth(),getHeight(),paint);paint.setShader(null);
        if(progress<.999f){rect.set(left,top,right,bottom);glass(canvas,rect,dp(34),1-progress);}
        if(progress>.001f){rect.set(left,dp(10),left+dp(56),dp(66));glass(canvas,rect,dp(28),progress);rect.set(right-dp(112),dp(10),right,dp(66));glass(canvas,rect,dp(28),progress);}
        rect.set(home.getLeft()+dp(1),home.getTop()+dp(1),home.getRight()-dp(1),home.getBottom()-dp(1));
        paint.setStyle(Paint.Style.FILL);paint.setColor(progress<.999f?0x34ffffff:0x12ffffff);canvas.drawRoundRect(rect,dp(28),dp(28),paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0x86ffffff);paint.setAlpha(Math.round(180*(1-progress)));canvas.drawRoundRect(rect,dp(28),dp(28),paint);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);
    }
    private void glass(Canvas canvas,RectF shape,float radius,float opacity){
        canvas.save();clip.reset();clip.addRoundRect(shape,radius,radius,Path.Direction.CW);canvas.clipPath(clip);
        if(backdrop!=null&&!backdrop.isRecycled()){paint.setAlpha(Math.round(opacity*255));canvas.drawBitmap(backdrop,null,new RectF(0,0,getWidth(),getHeight()),paint);paint.setAlpha(255);}
        paint.setColor(backdrop==null?0xa022282d:0x7622282d);paint.setAlpha(Math.round(Color.alpha(paint.getColor())*opacity));canvas.drawRect(shape,paint);paint.setAlpha(255);
        paint.setShader(new LinearGradient(0,shape.top,0,shape.bottom,new int[]{0x32ffffff,0x0bffffff,0x12637cf9},null,Shader.TileMode.CLAMP));paint.setAlpha(Math.round(opacity*255));canvas.drawRoundRect(shape,radius,radius,paint);paint.setShader(null);paint.setAlpha(255);canvas.restore();
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0x72ffffff);paint.setAlpha(Math.round(100*opacity));canvas.drawRoundRect(shape,radius,radius,paint);paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
    }
    private int dp(float n){return GlassUi.dp(getContext(),n);}
    @Override protected void onDetachedFromWindow(){if(animator!=null){animator.cancel();animator=null;}backdrop=null;super.onDetachedFromWindow();}
}
