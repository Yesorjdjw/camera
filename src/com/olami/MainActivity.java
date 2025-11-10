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
     private Button mBtnCapture;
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
    
    Camera camera;
    
    boolean isPreview = false;
    private static final int REQUEST_CODE_SELECT_PIC = 120;  
    private static final int MAX_FACE_NUM = 5;//鏈�澶у彲浠ユ娴嬪嚭鐨勪汉鑴告暟閲�  
    private int realFaceNum = 0;//瀹為檯妫�娴嬪嚭鐨勪汉鑴告暟閲�  
    private Bitmap bitMap;//閫夋嫨鐨勫浘鐗囩殑Bitmap瀵硅薄  
    private boolean hasDetected = false;//鏍囪鏄惁妫�娴嬪埌浜鸿劯  
    private Paint paint;//鐢讳汉鑴稿尯鍩熺敤鍒扮殑Paint  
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
		DisplayMetrics dm = new DisplayMetrics();//瀹氫箟DisplayMetrics瀵硅薄
	    getWindowManager().getDefaultDisplay().getMetrics(dm);//鍙栧緱绐楀彛灞炴��
	    mScreenCenterx = dm.widthPixels/2;//绐楀彛鐨勫搴�
	    mScreenCentery = dm.heightPixels/2; //绐楀彛鐨勯珮搴�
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
					mBtnStart.setText("褰曢煶涓�");
				    break;
				case MessageConst.CLIENT_ACTION_STOP_RECORED:
					mBtnStart.setText("璇嗗埆涓�");
					break;
				case MessageConst.CLIENT_ACTION_CANCEL_RECORED:
					mBtnStart.setText("寮�濮�");
					//mTextView.setText("宸插彇娑�");
					break;
				case MessageConst.CLIENT_ACTION_ON_ERROR:
					//mTextView.setText("閿欒浠ｇ爜锛�"+msg.arg1);
					mBtnStart.setText("寮�濮�");
					break;
				case MessageConst.CLIENT_ACTION_UPDATA_VOLUME:
					//mTextViewVolume.setText("闊抽噺: "+msg.arg1);
					break;
				case MessageConst.SERVER_ACTION_RETURN_RESULT:
					mBtnStart.setText("寮�濮�");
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
						promptString = "浣嶇疆鍋忓乏,";
					else if((centerx > mScreenCenterx)&&(Math.abs(centerx -mScreenCenterx)>100))				
						promptString = "浣嶇疆鍋忓彸,";
					if((centery < mScreenCentery)&&(Math.abs(mScreenCentery-centery) >200))
					{
						if("".equals(promptString))
							promptString = "浣嶇疆鍋忎笂";
						else
						    promptString += "骞朵笖鍋忎笂";
					}
					else if((centery > mScreenCentery)&&(Math.abs(centery -mScreenCenterx)>200))
					{
						if("".equals(promptString))
							promptString = "浣嶇疆鍋忎笅";
						else
						    promptString += "骞朵笖鍋忎笅";
					}
					if("".equals(promptString))
					{
						promptString = "浣嶇疆宸茬粡灞呬腑,鍙互鎷嶇収浜�";
						mIsCenter = true;
						capture();//鍙灞呬腑灏卞己琛屾媿鐓�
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
        // 璁剧疆surface涓嶉渶瑕佽嚜宸辩殑缁存姢缂撳瓨鍖�
        sView.getHolder().setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);
        // 鑾峰緱SurfaceView鐨凷urfaceHolder
        surfaceHodler = sView.getHolder();
        // 涓簊rfaceHolder娣诲姞涓�涓洖璋冪洃鍚櫒
        surfaceHodler.addCallback(new Callback() {
 
            public void surfaceDestroyed(SurfaceHolder arg0) {
                // 濡傛灉camera涓嶄负null锛岄噴鏀炬憚鍍忓ご
                if (camera != null) {
                    if (isPreview)
                        camera.stopPreview();
                    camera.release();
                    camera = null;
                }
            }
 
            public void surfaceCreated(SurfaceHolder arg0) {
                // 鎵撳紑鎽勫儚澶�
                initCamera(mCameraIndex);
 
            }
 
            public void surfaceChanged(SurfaceHolder arg0, int arg1, int arg2,
                    int arg3) {
            }
          });
       
		
        mBtnCapture = (Button) findViewById(R.id.btn_capture);
        mBtnStart = (Button) findViewById(R.id.btn_start);
//		mBtnStop = (Button) findViewById(R.id.btn_stop);
//		mBtnCancel = (Button) findViewById(R.id.btn_cancel);
//		mBtnSend = (Button) findViewById(R.id.btn_send);
//		mInputTextView = (TextView) findViewById(R.id.tv_inputText);
//		mEditText = (EditText) findViewById(R.id.et_content);
//		mTextView = (TextView) findViewById(R.id.tv_result);
//		mTextViewVolume = (TextView) findViewById(R.id.tv_volume);
				
        mBtnCapture.setOnClickListener(new OnClickListener() {

        	 @Override
             public void onClick(View v) {
                     capture();
             }
     });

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
//				mBtnStart.setText("寮�濮�");
//				Log.i("led","MusicActivity mBtnStop onclick 寮�濮�");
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
//				mInputTextView.setText("杈撳叆: "+mEditText.getText());
//			}			
//		});
//	
		mFaceView = (FaceView)findViewById(R.id.faceView);
		mFaceView.setHandler(mHandler);
	}
	
	@SuppressLint("NewApi")
	private void initCamera(int cameraIndex) {
        if (!isPreview) {
            // 姝ゅ榛樿鎵撳紑鍚庣疆鎽勫儚澶�
            // 閫氳繃浼犲叆鍙傛暟鍙互鎵撳紑鍓嶇疆鎽勫儚澶�
            camera = Camera.open(cameraIndex);
            camera.setDisplayOrientation(90);
        }
        if (!isPreview && camera != null) {
            Camera.Parameters parameters = camera.getParameters();
            // 璁剧疆棰勮鐓х墖鐨勫ぇ灏�
            parameters.setPreviewSize(screenWidth, screenHeight);
            // 璁剧疆棰勮鐓х墖鏃舵瘡绉掓樉绀哄灏戝抚鐨勬渶灏忓�煎拰鏈�澶у��
            //parameters.setPreviewFpsRange(4, 10);
            // 璁剧疆鐓х墖鐨勬牸寮�
            //parameters.setPictureFormat(ImageFormat.JPEG);
            // 璁剧疆JPG鐓х墖鐨勮川閲�
            //parameters.set("jpeg-quality", 85);
            // 璁剧疆鐓х墖鐨勫ぇ灏�
            parameters.setPictureSize(screenWidth, screenHeight);
            // 閫氳繃SurfaceView鏄剧ず鍙栨櫙鐢婚潰
            try {
                camera.setPreviewDisplay(surfaceHodler);
            } catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            // 寮�濮嬮瑙�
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
		if (camera != null && isPreview) {

            camera.takePicture(new ShutterCallback() {
        		 
	                public void onShutter() {
	                    // 鎸変笅蹇棬鐬棿浼氭墽琛屾澶勪唬鐮�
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
        
        // 鍒涘缓涓�涓綅浜嶴D鍗′笂鐨勬枃浠�
        long time = System.currentTimeMillis();
        String fileName = Environment.getExternalStorageDirectory().toString()+"/"+ time +".jpg";
        File file = new File(fileName);
        FileOutputStream  fileOutStream=null;
        try {
            fileOutStream=new FileOutputStream(file);
            //鎶婁綅鍥捐緭鍑哄埌鎸囧畾鐨勬枃浠朵腑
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
         paint.setStyle(Paint.Style.STROKE);//璁剧疆璇濆嚭鐨勬槸绌哄績鏂规鑰屼笉鏄疄蹇冩柟鍧�  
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
