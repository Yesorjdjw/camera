package com.olami;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

import org.json.JSONArray;
import org.json.JSONObject;

import ai.olami.aiCloudService.sdk.data.UserData;
import ai.olami.aiCloudService.sdk.engin.OlamiVoiceRecognizer;
import ai.olami.aiCloudService.sdk.interfaces.IOlamiVoiceRecognizerListener;
import ai.olami.core.voice.tts.ITtsListener;
import ai.olami.core.voice.tts.Tts;
import ai.olami.core.voice.tts.TtsPlayer;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Bitmap.CompressFormat;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.hardware.Camera;
import android.hardware.Camera.AutoFocusCallback;
import android.hardware.Camera.PictureCallback;
import android.hardware.Camera.ShutterCallback;
import android.media.FaceDetector;
import android.media.FaceDetector.Face;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.telephony.TelephonyManager;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceHolder.Callback;
import android.view.SurfaceView;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

@SuppressLint("NewApi")
public class MainActivity extends Activity implements Camera.FaceDetectionListener{
	private Handler mHandler;
	private Button mBtnStart;
	private Button mBtnStop;
	private Button mBtnCancel;
	private Button mBtnSend;
	private EditText mEditText;
	private TextView mTextView;
	private TextView mInputTextView;
	private TextView mTextViewVolume;
	private OlamiVoiceRecognizer mOlamiVoiceRecognizer;
	private OlamiVoiceRecognizerListener mOlamiVoiceRecognizerListener;
	
	SurfaceView sView;
    SurfaceHolder surfaceHodler;
    int screenWidth, screenHeight;
    // 定义系统所用的照相机
    Camera camera;
    // 是否存在预览中
    boolean isPreview = false;
    private static final int REQUEST_CODE_SELECT_PIC = 120;  
    private static final int MAX_FACE_NUM = 5;//最大可以检测出的人脸数量  
    private int realFaceNum = 0;//实际检测出的人脸数量  
    private Bitmap bitMap;//选择的图片的Bitmap对象  
    private boolean hasDetected = false;//标记是否检测到人脸  
    private Paint paint;//画人脸区域用到的Paint  
    private FaceView mFaceView;
    private static int mCameraIndex = 0;
    private float mLeft,mRight,mTop,mBottom;
    private int mScreenCenterx;
    private int mScreenCentery;
    private static boolean mIsCenter = false;
    private static boolean mIsRecording = false;
    
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.layout_camera);
		initHandler();
		initView();
		initViaVoiceRecognizerListener();
		init();
		initTts();
		//initPaint();
		DisplayMetrics dm = new DisplayMetrics();//定义DisplayMetrics对象
	    getWindowManager().getDefaultDisplay().getMetrics(dm);//取得窗口属性
	    mScreenCenterx = dm.widthPixels/2;//窗口的宽度
	    mScreenCentery = dm.heightPixels/2; //窗口的高度
	}
	
	private void initTts()
	{
		TtsPlayer.create(MainActivity.this);
		TtsPlayer.setVol(80);
	}
	
	private void initHandler()
	{
		mHandler = new Handler(){
			@Override
			public void handleMessage(Message msg)
			{
				switch (msg.what){
				case MessageConst.CLIENT_ACTION_START_RECORED:
					mBtnStart.setText("录音中");
				    break;
				case MessageConst.CLIENT_ACTION_STOP_RECORED:
					mBtnStart.setText("识别中");
					break;
				case MessageConst.CLIENT_ACTION_CANCEL_RECORED:
					mBtnStart.setText("开始");
					//mTextView.setText("已取消");
					break;
				case MessageConst.CLIENT_ACTION_ON_ERROR:
					//mTextView.setText("错误代码："+msg.arg1);
					mBtnStart.setText("开始");
					break;
				case MessageConst.CLIENT_ACTION_UPDATA_VOLUME:
					//mTextViewVolume.setText("音量: "+msg.arg1);
					break;
				case MessageConst.SERVER_ACTION_RETURN_RESULT:
					mBtnStart.setText("开始");
					try{
						String message = (String) msg.obj;
						String input = null;
						JSONObject jsonObject = new JSONObject(message);
						JSONArray jArrayNli = jsonObject.optJSONObject("data").optJSONArray("nli");
						JSONObject jObj = jArrayNli.optJSONObject(0);
						JSONArray jArraySemantic = null;
						if(message.contains("semantic"))
						{
						  jArraySemantic = jObj.getJSONArray("semantic");
						  String modifier = jArraySemantic.optJSONObject(0).optJSONArray("modifier").optString(0);
						  if("take_photo".equals(modifier))
							  capture();	
						  else if("switch_camera".equals(modifier))
							  switchCamera();
						}
						else{
						  Log.i("ppp","result error");
						}
					}
					catch(Exception e)
					{
						e.printStackTrace();
					}					
					break;	
				case MessageConst.CLIENT_ACTION_UPDATA_FACEDECTION_DATA:
					if(mIsRecording)
						break;
					RectF rect = (RectF) msg.obj;
					mLeft = rect.left;
					mRight = rect.right;
					mTop = rect.top;
					mBottom = rect.bottom;
					float centerx = mLeft +(mRight - mLeft)/2;
					float centery = mTop + (mBottom-mTop)/2;
					String promptString = "";
					if(centerx<mScreenCenterx && Math.abs(mScreenCenterx-centerx) >100)
						promptString = "位置偏左,";
					else if((centerx > mScreenCenterx)&&(Math.abs(centerx -mScreenCenterx)>100))				
						promptString = "位置偏右,";
					if((centery < mScreenCentery)&&(Math.abs(mScreenCentery-centery) >200))
					{
						if("".equals(promptString))
							promptString = "位置偏上";
						else
						    promptString += "并且偏上";
					}
					else if((centery > mScreenCentery)&&(Math.abs(centery -mScreenCenterx)>200))
					{
						if("".equals(promptString))
							promptString = "位置偏下";
						else
						    promptString += "并且偏下";
					}
					if("".equals(promptString))
					{
						promptString = "位置已经居中,可以拍照了";
						mIsCenter = true;
						capture();//只要居中就强行拍照
					}
					else
					{
						mIsCenter = false;
					}
					//Toast.makeText(MainActivity.this, promptString, Toast.LENGTH_SHORT).show();
					ITtsListener ttsListener = new ITtsListener()
					{

						public void onPlayEnd() {
							if(mIsCenter)
							{
								if(mOlamiVoiceRecognizer != null)
									mOlamiVoiceRecognizer.start();	
							}
						}

						public void onPlayFlagEnd(String arg0) {
							
						}

						public void onTTSPower(long arg0) {
							
						}
						
					};
					TtsPlayer.playText(MainActivity.this, promptString, ttsListener,Tts.TTS_SYSTEM_PRIORITY);	
					break;
				}
			}
		};
	}
	
	@SuppressWarnings("deprecation")
	private void initView()
	{
		 sView = (SurfaceView) findViewById(R.id.sView);
        // 设置surface不需要自己的维护缓存区
        sView.getHolder().setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);
        // 获得SurfaceView的SurfaceHolder
        surfaceHodler = sView.getHolder();
        // 为srfaceHolder添加一个回调监听器
        surfaceHodler.addCallback(new Callback() {
 
            public void surfaceDestroyed(SurfaceHolder arg0) {
                // 如果camera不为null，释放摄像头
                if (camera != null) {
                    if (isPreview)
                        camera.stopPreview();
                    camera.release();
                    camera = null;
                }
            }
 
            public void surfaceCreated(SurfaceHolder arg0) {
                // 打开摄像头
                initCamera(mCameraIndex);
 
            }
 
            public void surfaceChanged(SurfaceHolder arg0, int arg1, int arg2,
                    int arg3) {
            }
          });
       
		
		mBtnStart = (Button) findViewById(R.id.btn_start);
//		mBtnStop = (Button) findViewById(R.id.btn_stop);
//		mBtnCancel = (Button) findViewById(R.id.btn_cancel);
//		mBtnSend = (Button) findViewById(R.id.btn_send);
//		mInputTextView = (TextView) findViewById(R.id.tv_inputText);
//		mEditText = (EditText) findViewById(R.id.et_content);
//		mTextView = (TextView) findViewById(R.id.tv_result);
//		mTextViewVolume = (TextView) findViewById(R.id.tv_volume);
				
		mBtnStart.setOnClickListener(new OnClickListener(){

			public void onClick(View v) {
				if(mOlamiVoiceRecognizer != null)
					mOlamiVoiceRecognizer.start();	
				//capture(v);
			}			
		});
		
//		mBtnStop.setOnClickListener(new OnClickListener(){
//
//			@Override
//			public void onClick(View v) {
//				if(mOlamiVoiceRecognizer != null)
//					mOlamiVoiceRecognizer.stop();	
//				mBtnStart.setText("开始");
//				Log.i("led","MusicActivity mBtnStop onclick 开始");
//			}			
//		});
//		
//		mBtnCancel.setOnClickListener(new OnClickListener(){
//
//			@Override
//			public void onClick(View v) {
//				if(mOlamiVoiceRecognizer != null)
//					mOlamiVoiceRecognizer.cancel();	
//			}			
//		});
//		
//		mBtnSend.setOnClickListener(new OnClickListener(){
//
//			@Override
//			public void onClick(View v) {				
//				if(mOlamiVoiceRecognizer != null)
//					mOlamiVoiceRecognizer.sendText(mEditText.getText().toString());					
//				mInputTextView.setText("输入: "+mEditText.getText());
//			}			
//		});
//	
		mFaceView = (FaceView)findViewById(R.id.faceView);
		mFaceView.setHandler(mHandler);
	}
	
	@SuppressLint("NewApi")
	private void initCamera(int cameraIndex) {
        if (!isPreview) {
            // 此处默认打开后置摄像头
            // 通过传入参数可以打开前置摄像头
            camera = Camera.open(cameraIndex);
            camera.setDisplayOrientation(90);
        }
        if (!isPreview && camera != null) {
            Camera.Parameters parameters = camera.getParameters();
            // 设置预览照片的大小
            parameters.setPreviewSize(screenWidth, screenHeight);
            // 设置预览照片时每秒显示多少帧的最小值和最大值
            //parameters.setPreviewFpsRange(4, 10);
            // 设置照片的格式
            //parameters.setPictureFormat(ImageFormat.JPEG);
            // 设置JPG照片的质量
            //parameters.set("jpeg-quality", 85);
            // 设置照片的大小
            parameters.setPictureSize(screenWidth, screenHeight);
            // 通过SurfaceView显示取景画面
            try {
                camera.setPreviewDisplay(surfaceHodler);
            } catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            // 开始预览
            camera.startPreview();
            int maxNum = parameters.getMaxNumDetectedFaces();
            if (parameters.getMaxNumDetectedFaces() > 1)
            {
               camera.startFaceDetection();
               camera.setFaceDetectionListener(MainActivity.this);
            }
            isPreview = true;
        }
    }
 
	@SuppressLint("NewApi")
	public void capture() {
        if (camera != null) {
            
        	camera.takePicture(new ShutterCallback() {
        		 
	                public void onShutter() {
	                    // 按下快门瞬间会执行此处代码
	                }
               }, null, new Camera.PictureCallback() {
	            public void onPictureTaken(byte[] bytes, Camera camera) {
	                savePicture(bytes);
	               
	                camera.stopPreview();
	                camera.stopFaceDetection();
	                camera.startPreview();
	                camera.startFaceDetection();
	                isPreview=true;
	            }
	        });
        }
    }
    
	private void switchCamera()
	{
	   if (null != camera) {
		 camera.release();
		 camera = null;
        }
	    isPreview = false;
		if(mCameraIndex == 1)
		{
		   mCameraIndex = 0;
		   initCamera(mCameraIndex);
		}else if(mCameraIndex == 0)
		{
		   mCameraIndex = 1;
		   initCamera(mCameraIndex);
		}	
	}
	
    public void savePicture(byte[] bytes) {

    	final Bitmap bm = BitmapFactory.decodeByteArray(bytes, 0,  bytes.length);
        
        // 创建一个位于SD卡上的文件
        long time = System.currentTimeMillis();
        String fileName = Environment.getExternalStorageDirectory().toString()+"/"+ time +".jpg";
        File file = new File(fileName);
        FileOutputStream  fileOutStream=null;
        try {
            fileOutStream=new FileOutputStream(file);
            //把位图输出到指定的文件中
            bm.compress(CompressFormat.JPEG, 100, fileOutStream);
            fileOutStream.close();
        } catch (IOException io) {
            io.printStackTrace();
        }          
    }	      
    
    /*private void initPaint()
    {
    	 paint = new Paint();  
         paint.setColor(Color.BLUE);  
         paint.setStrokeWidth(2);  
         paint.setStyle(Paint.Style.STROKE);//设置话出的是空心方框而不是实心方块  
    }*/

    
	public void init()
    {
    	//initHandler();
    	mOlamiVoiceRecognizer = new OlamiVoiceRecognizer(MainActivity.this);
    	TelephonyManager telephonyManager=(TelephonyManager) this.getSystemService(this.getBaseContext().TELEPHONY_SERVICE);
    	String imei=telephonyManager.getDeviceId();
    	mOlamiVoiceRecognizer.init(imei);//set null if you do not want to notify olami server.
    	
    	mOlamiVoiceRecognizer.setListener(mOlamiVoiceRecognizerListener);
    	mOlamiVoiceRecognizer.setLocalization(OlamiVoiceRecognizer.LANGUAGE_SIMPLIFIED_CHINESE);
    	mOlamiVoiceRecognizer.setAuthorization("51a4bb56ba954655a4fc834bfdc46af1","asr","68bff251789b426896e70e888f919a6d","nli");    	
    	mOlamiVoiceRecognizer.setVADTailTimeout(2000);
    	mOlamiVoiceRecognizer.setLatitudeAndLongitude(31.155364678184498,121.34882432933009); 
    }
	
	private void initViaVoiceRecognizerListener()
	{
		mOlamiVoiceRecognizerListener = new OlamiVoiceRecognizerListener();
	}
	private class OlamiVoiceRecognizerListener implements IOlamiVoiceRecognizerListener{

		public void onError(int errCode) {
			mHandler.sendMessage(mHandler.obtainMessage(MessageConst.CLIENT_ACTION_ON_ERROR,errCode,0));
			mIsRecording = false;

		}

		public void onEndOfSpeech() {
			mHandler.sendEmptyMessage(MessageConst.CLIENT_ACTION_STOP_RECORED);	
			mIsRecording = false;
		}

		public void onBeginningOfSpeech() {
			mHandler.sendEmptyMessage(MessageConst.CLIENT_ACTION_START_RECORED);	
			mIsRecording = true;
		}

		public void onResult(String result, int type) {
			mHandler.sendMessage(mHandler.obtainMessage(MessageConst.SERVER_ACTION_RETURN_RESULT, type, 0, result));
			mIsRecording = false;
		}

		public void onCancel() {
			mHandler.sendEmptyMessage(MessageConst.CLIENT_ACTION_CANCEL_RECORED);
			mIsRecording = false;

		}

		public void onUpdateVolume(int volume) {
			mHandler.sendMessage(mHandler.obtainMessage(MessageConst.CLIENT_ACTION_UPDATA_VOLUME, volume, 0, null));
		}
		
	}

	public static void prepareMatrix(Matrix matrix, boolean mirror, int displayOrientation,
            int viewWidth, int viewHeight) {
		// Need mirror for front camera.
		matrix.setScale(mirror ? -1 : 1, 1);
		// This is the value for android.hardware.Camera.setDisplayOrientation.
		matrix.postRotate(displayOrientation);
		// Camera driver coordinates range from (-1000, -1000) to (1000, 1000).
		// UI coordinates range from (0, 0) to (width, height).
		matrix.postScale(viewWidth / 2000f, viewHeight / 2000f);
		matrix.postTranslate(viewWidth / 2f, viewHeight / 2f);
	}
	
	public void onFaceDetection(Camera.Face[] faces,Camera camera) {

		mFaceView.setFaces(faces);
	}
	
}
