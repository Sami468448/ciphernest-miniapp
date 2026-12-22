package com.noor.dafq;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

public class AspectImageView extends AppCompatImageView {
    private float ratio = 1f;

    public AspectImageView(Context c) {
        super(c);
    }

    public AspectImageView(Context c, AttributeSet a) {
        super(c, a);
    }

    void setRatio(float r) {
        if (Math.abs(r - ratio) > 0.001f) {
            ratio = r;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, Math.round(width * ratio));
    }
}
