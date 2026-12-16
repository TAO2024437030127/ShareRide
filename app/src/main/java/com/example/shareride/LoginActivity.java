package com.example.shareride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import com.example.shareride.model.User;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.PasswordUtil;
import com.example.shareride.util.Validator;

import org.json.JSONObject;

public class LoginActivity extends BaseActivity {
    private EditText usernameInput;
    private EditText passwordInput;
    private Button loginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean loggedIn=false;
        try{
            loggedIn=session.isLogin()&&repository.findUserById(session.getUserId())!=null;
        }catch(Exception e){
            loggedIn=false;
        }
        if(loggedIn){
            startActivity(new Intent(this,HomeActivity.class));
            finish();
            return;
        }
        session.clear();
        setContentView(R.layout.activity_login);
        usernameInput=findViewById(R.id.usernameInput);
        passwordInput=findViewById(R.id.passwordInput);
        loginButton=findViewById(R.id.loginButton);
        View registerLink=findViewById(R.id.registerLink);
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                login();
            }
        });
        registerLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(RegisterActivity.class);
            }
        });
    }

    private void login() {
        final String username=usernameInput.getText().toString().trim();
        final String password=passwordInput.getText().toString();
        if(Validator.isBlank(username)){
            toast(R.string.toast_input_username);
            return;
        }
        if(Validator.isBlank(password)){
            toast(R.string.toast_input_password);
            return;
        }
        User local=repository.findUserByUsername(username);
        if(local!=null&&PasswordUtil.matches(password,local.salt,local.password)){
            enter(local.id);
            return;
        }
        final CloudConfig config=new CloudConfig(this);
        if(!config.isConfigured()){
            toast(R.string.toast_login_fail);
            return;
        }
        loginButton.setEnabled(false);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                User found=null;
                String error=null;
                try{
                    JSONObject item=CloudApi.findUser(config,"username",username);
                    if(item!=null){
                        User candidate=CloudApi.toUser(item);
                        if(PasswordUtil.matches(password,candidate.salt,candidate.password)){
                            found=candidate;
                        }
                    }
                }catch(Exception e){
                    error=e.getMessage();
                }
                final User cloudUser=found;
                final String reason=error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        loginButton.setEnabled(true);
                        if(cloudUser!=null){
                            long userId=repository.cacheCloudUser(cloudUser);
                            if(userId>0){
                                enter((int)userId);
                                return;
                            }
                        }
                        toast(reason==null?getString(R.string.toast_login_fail):getString(R.string.toast_login_cloud_fail)+"\n"+reason);
                    }
                });
            }
        });
    }

    private void enter(int userId) {
        session.setUserId(userId);
        toast(R.string.toast_login_ok);
        startActivity(new Intent(this,HomeActivity.class));
        finish();
    }
}
