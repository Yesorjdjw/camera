package com.olami;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Camera;
import android.os.Handler;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

public class FaceView extends View {
    private Camera.Face[] mFaces;
    private Paint mPaint;
    private Matrix matrix = new Matrix();
    private RectF mRectF = new RectF();
    private Handler mHandler;
    private long mCurrentTime;
    public void setFaces(Camera.Face[] faces) {
        mFaces = faces;
        invalidate();
    }

    public FaceView(Context context) {
        super(context);
        init(context);
    }

    public FaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public FaceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    public void init(Context context) {
        mPaint = new Paint();
        mPaint.setColor(Color.RED);
        mPaint.setStrokeWidth(5f);
        mPaint.setStyle(Paint.Style.STROKE);

    }
    
    public void setHandler(Handler handler)
    {
    	mHandler = handler;
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mFaces == null || mFaces.length < 0) {
            return;
        }
        MainActivity.prepareMatrix(matrix, false, 270, getWidth(), getHeight());
        canvas.save();
        matrix.postRotate(0);
        canvas.rotate(-0);
        RectF tempRectF = new RectF();
        long tempTime = System.currentTimeMillis();
        for (int i = 0; i < mFaces.length; i++) {
            mRectF.set(mFaces[i].rect);
            float temp = mRectF.top;
            mRectF.top = -mRectF.bottom;
            mRectF.bottom = - temp;           
            matrix.mapRect(mRectF);
            canvas.drawRect(mRectF, mPaint);
            tempRectF.set(mRectF);
            if((mCurrentTime == 0) ||((tempTime-mCurrentTime)/1000) >= 4)
            {
            	mHandler.sendMessage(mHandler.obtainMessage(MessageConst.CLIENT_ACTION_UPDATA_FACEDECTION_DATA, tempRectF));
            	mCurrentTime = tempTime;
            }
            Log.i("ppp","mRectF.left = "+mRectF.left+"   mRectF.right = "+mRectF.right);
        }
        canvas.restore();
    }
}
