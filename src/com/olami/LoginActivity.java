package com.olami;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class LoginActivity extends Activity {

    private static final String DEFAULT_USERNAME = "lzj";
    private static final String DEFAULT_PASSWORD = "32319500075";

    private EditText mUsernameEditText;
    private EditText mPasswordEditText;
    private Button mLoginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);
        initViews();
    }

    private void initViews() {
        mUsernameEditText = (EditText) findViewById(R.id.et_username);
        mPasswordEditText = (EditText) findViewById(R.id.et_password);
        mLoginButton      = (Button)   findViewById(R.id.btn_login);

        mPasswordEditText.setImeOptions(EditorInfo.IME_ACTION_DONE);

        mPasswordEditText.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                boolean isEnter = event != null
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
                if (actionId == EditorInfo.IME_ACTION_DONE || isEnter) {
                    attemptLogin();
                    return true;
                }
                return false;
            }
        });

        mLoginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        String username = mUsernameEditText.getText() != null
                ? mUsernameEditText.getText().toString().trim() : "";
        String password = mPasswordEditText.getText() != null
                ? mPasswordEditText.getText().toString() : "";

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, R.string.login_empty_hint, Toast.LENGTH_SHORT).show();
            return;
        }

        hideKeyboard();

        if (DEFAULT_USERNAME.equals(username) && DEFAULT_PASSWORD.equals(password)) {
            launchNext();
        } else {
            Toast.makeText(this, R.string.login_error_hint, Toast.LENGTH_SHORT).show();
        }
    }

    private void hideKeyboard() {
        View view = getCurrentFocus();
        if (view != null) {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    private void launchNext() {
        Intent intent = new Intent(this, MainActivity.class); 
        startActivity(intent);
        finish();
    }
    public void onLoginClick(View v){
    	
    	TextView show = (TextView) findViewById(R.id.et_username);
    	show.setText("");
    	TextView apply = (TextView) findViewById(R.id.et_password);
    	apply.setText("");
    	 mUsernameEditText = (EditText) findViewById(R.id.et_username);
         mPasswordEditText = (EditText) findViewById(R.id.et_password);
         mLoginButton      = (Button)   findViewById(R.id.btn_login);
    	String username = mUsernameEditText.getText() != null
                ? mUsernameEditText.getText().toString().trim() : "";
        String password = mPasswordEditText.getText() != null
                ? mPasswordEditText.getText().toString() : "";
		  
    	if (DEFAULT_USERNAME.equals(username) && DEFAULT_PASSWORD.equals(password)) {
            launchNext();
        } else {
            Toast.makeText(this, R.string.login_error_hint, Toast.LENGTH_SHORT).show();
        }
    }
    	
    }

