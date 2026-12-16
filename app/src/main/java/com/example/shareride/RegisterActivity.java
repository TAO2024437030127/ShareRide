package com.example.shareride;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import com.example.shareride.model.User;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.PasswordUtil;
import com.example.shareride.util.Validator;

public class RegisterActivity extends BaseActivity {
    private EditText nameInput;
    private EditText studentIdInput;
    private EditText phoneInput;
    private EditText usernameInput;
    private EditText passwordInput;
    private EditText confirmInput;
    private Button registerButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        bindHeader(R.string.header_register);
        showBackButton();
        nameInput=findViewById(R.id.nameInput);
        studentIdInput=findViewById(R.id.studentIdInput);
        phoneInput=findViewById(R.id.phoneInput);
        usernameInput=findViewById(R.id.usernameInput);
        passwordInput=findViewById(R.id.passwordInput);
        confirmInput=findViewById(R.id.confirmInput);
        registerButton=findViewById(R.id.registerButton);
        View loginLink=findViewById(R.id.loginLink);
        registerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                register();
            }
        });
        loginLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });
    }

    private void register() {
        String name=nameInput.getText().toString().trim();
        String studentId=studentIdInput.getText().toString().trim();
        String phone=phoneInput.getText().toString().trim();
        String username=usernameInput.getText().toString().trim();
        String password=passwordInput.getText().toString();
        String confirm=confirmInput.getText().toString();
        if(Validator.isBlank(name)||Validator.isBlank(studentId)||Validator.isBlank(phone)||Validator.isBlank(username)||Validator.isBlank(password)||Validator.isBlank(confirm)){
            toast(R.string.toast_register_empty);
            return;
        }
        if(!Validator.isStudentId(studentId)){
            toast(R.string.toast_student_id_format);
            return;
        }
        if(!Validator.isPhone(phone)){
            toast(R.string.toast_phone_format);
            return;
        }
        if(repository.findUserByUsername(username)!=null){
            toast(R.string.toast_username_used);
            return;
        }
        if(repository.findUserByStudentId(studentId)!=null){
            toast(R.string.toast_student_id_used);
            return;
        }
        if(!password.equals(confirm)){
            toast(R.string.toast_password_diff);
            return;
        }
        final User user=new User();
        user.username=username;
        String salt=PasswordUtil.newSalt();
        user.salt=salt;
        user.password=PasswordUtil.hash(password,salt);
        user.name=name;
        user.studentId=studentId;
        user.phone=phone;

        final CloudConfig config=new CloudConfig(this);
        final boolean cloudEnabled=config.isConfigured();
        registerButton.setEnabled(false);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                String conflict=null;
                String remoteId=null;
                boolean synced=!cloudEnabled;
                if(cloudEnabled){
                    try{
                        if(CloudApi.findUser(config,"username",user.username)!=null){
                            conflict=getString(R.string.toast_username_used);
                        }else if(CloudApi.findUser(config,"studentId",user.studentId)!=null){
                            conflict=getString(R.string.toast_student_id_used);
                        }else{
                            remoteId=CloudApi.createUser(config,user);
                            synced=true;
                        }
                    }catch(Exception e){
                        // Offline or cloud unreachable: keep the account on this phone and
                        // upload it during the next sync instead of blocking sign-up.
                        conflict=null;
                    }
                }
                final String blocked=conflict;
                final String remote=remoteId;
                final boolean uploaded=synced;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        registerButton.setEnabled(true);
                        if(blocked!=null){
                            toast(blocked);
                            return;
                        }
                        user.remoteId=remote;
                        long userId=repository.insertUser(user);
                        if(userId<=0){
                            toast(R.string.toast_register_empty);
                            return;
                        }
                        session.setUserId((int)userId);
                        toast(uploaded?getString(R.string.toast_register_ok):getString(R.string.toast_register_local_only));
                        restartTo(HomeActivity.class);
                    }
                });
            }
        });
    }
}
