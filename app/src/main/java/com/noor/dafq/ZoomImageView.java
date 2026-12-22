package com.noor.dafq;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewParent;

import androidx.appcompat.widget.AppCompatImageView;

public class ZoomImageView extends AppCompatImageView {
    private final Matrix base = new Matrix();
    private final Matrix user = new Matrix();
    private final Matrix draw = new Matrix();
    private final float[] values = new float[9];
    private final ScaleGestureDetector scaler;
    private final GestureDetector gestures;
    private Runnable onTap;
    private static final float MAX = 6f;

    public ZoomImageView(Context c) {
        this(c, null);
    }

    public ZoomImageView(Context c, AttributeSet a) {
        super(c, a);
        setScaleType(ScaleType.MATRIX);
        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                float s = scale();
                float f = d.getScaleFactor();
                if (s * f > MAX) f = MAX / s;
                if (s * f < 0.8f) f = 0.8f / s;
                user.postScale(f, f, d.getFocusX(), d.getFocusY());
                apply();
                return true;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector d) {
                if (scale() < 1f) animateTo(1f, getWidth() / 2f, getHeight() / 2f);
            }
        });
        gestures = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (onTap != null) onTap.run();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (scale() > 1.05f) animateTo(1f, e.getX(), e.getY());
                else animateTo(2.6f, e.getX(), e.getY());
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (scale() <= 1.01f) return false;
                user.postTranslate(-dx, -dy);
                apply();
                return true;
            }
        });
    }

    void setOnTap(Runnable r) {
        onTap = r;
    }

    boolean zoomed() {
        return scale() > 1.02f;
    }

    void reset() {
        user.reset();
        apply();
    }

    private float scale() {
        user.getValues(values);
        return values[Matrix.MSCALE_X];
    }

    @Override
    public void setImageDrawable(Drawable d) {
        super.setImageDrawable(d);
        fit();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        fit();
    }

    private void fit() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0) return;
        float dw = d.getIntrinsicWidth(), dh = d.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) return;
        float s = Math.min(getWidth() / dw, getHeight() / dh);
        base.reset();
        base.postScale(s, s);
        base.postTranslate((getWidth() - dw * s) / 2f, (getHeight() - dh * s) / 2f);
        apply();
    }

    private void apply() {
        clamp();
        draw.set(base);
        draw.postConcat(user);
        setImageMatrix(draw);
    }

    private void clamp() {
        Drawable d = getDrawable();
        if (d == null) return;
        Matrix m = new Matrix(base);
        m.postConcat(user);
        RectF r = new RectF(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        m.mapRect(r);
        float dx = 0, dy = 0;
        float w = getWidth(), h = getHeight();
        if (r.width() <= w) dx = (w - r.width()) / 2f - r.left;
        else if (r.left > 0) dx = -r.left;
        else if (r.right < w) dx = w - r.right;
        if (r.height() <= h) dy = (h - r.height()) / 2f - r.top;
        else if (r.top > 0) dy = -r.top;
        else if (r.bottom < h) dy = h - r.bottom;
        user.postTranslate(dx, dy);
    }

    private boolean atEdge(float dx) {
        Drawable d = getDrawable();
        if (d == null) return true;
        Matrix m = new Matrix(base);
        m.postConcat(user);
        RectF r = new RectF(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        m.mapRect(r);
        if (dx > 0) return r.left >= -1;
        return r.right <= getWidth() + 1;
    }

    private void animateTo(float target, float fx, float fy) {
        float start = scale();
        ValueAnimator va = ValueAnimator.ofFloat(start, target);
        va.setDuration(220);
        va.addUpdateListener(an -> {
            float want = (float) an.getAnimatedValue();
            float f = want / scale();
            user.postScale(f, f, fx, fy);
            apply();
        });
        va.start();
    }

    private float lastX;

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        gestures.onTouchEvent(e);
        ViewParent parent = getParent();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getX();
                if (parent != null) parent.requestDisallowInterceptTouchEvent(zoomed());
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (parent != null && e.getPointerCount() == 1) {
                    float dx = e.getX() - lastX;
                    boolean free = zoomed() && !atEdge(dx);
                    parent.requestDisallowInterceptTouchEvent(free || scaler.isInProgress());
                }
                lastX = e.getX();
                break;
            default:
                break;
        }
        return true;
    }
}
