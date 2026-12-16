package com.example.shareride;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.shareride.db.Repository;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.Validator;

public class ProfileActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        bindHeader(R.string.header_profile);
        setupBottomNav(R.id.navProfile);
        Button myRidesButton=findViewById(R.id.myRidesButton);
        Button myRecordsButton=findViewById(R.id.myRecordsButton);
        Button pickerTestButton=findViewById(R.id.pickerTestButton);
        Button onlineBoardButton=findViewById(R.id.onlineBoardButton);
        Button serverSettingsButton=findViewById(R.id.serverSettingsButton);
        Button logoutButton=findViewById(R.id.logoutButton);
        onlineBoardButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(OnlineRidesActivity.class);
            }
        });
        serverSettingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCloudDialog();
            }
        });
        myRidesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                RideListActivity.startOwnerMode(ProfileActivity.this);
            }
        });
        myRecordsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(RecordListActivity.class);
            }
        });
        pickerTestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(PickerTestActivity.class);
            }
        });
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmLogout();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        if(!requireCurrentUser()){
            return;
        }
        String name=Validator.isBlank(currentUser.name)?getString(R.string.profile_not_set):currentUser.name;
        TextView avatarText=findViewById(R.id.avatarText);
        TextView profileName=findViewById(R.id.profileName);
        TextView profileUsername=findViewById(R.id.profileUsername);
        TextView nameValue=findViewById(R.id.nameValue);
        TextView usernameValue=findViewById(R.id.usernameValue);
        TextView studentIdValue=findViewById(R.id.studentIdValue);
        TextView phoneValue=findViewById(R.id.phoneValue);
        avatarText.setText(name.substring(0,1));
        profileName.setText(name);
        profileUsername.setText(currentUser.username);
        nameValue.setText(name);
        usernameValue.setText(currentUser.username);
        studentIdValue.setText(Validator.isBlank(currentUser.studentId)?getString(R.string.profile_not_set):currentUser.studentId);
        phoneValue.setText(Validator.isBlank(currentUser.phone)?getString(R.string.profile_not_set):currentUser.phone);
    }

    private void showCloudDialog() {
        final CloudConfig config=new CloudConfig(this);
        int margin=(int)(getResources().getDisplayMetrics().density*20);
        int padding=(int)(getResources().getDisplayMetrics().density*14);
        LinearLayout wrapper=new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(margin,margin/2,margin,0);
        TextView guide=new TextView(this);
        guide.setText(R.string.dialog_cloud_msg);
        guide.setTextSize(13);
        guide.setPadding(0,0,0,padding);
        wrapper.addView(guide,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        final EditText appIdInput=addField(wrapper,getString(R.string.cloud_app_id),config.getAppId(),padding);
        final EditText restKeyInput=addField(wrapper,getString(R.string.cloud_rest_key),config.getRestKey(),padding);
        final EditText hostInput=addField(wrapper,getString(R.string.cloud_host),config.getHost(),padding);
        final EditText tableInput=addField(wrapper,getString(R.string.cloud_table),config.getTable(),padding);
        ScrollView scroll=new ScrollView(this);
        scroll.addView(wrapper);
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_cloud_title)
                .setView(scroll)
                .setPositiveButton(R.string.btn_confirm,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        config.setAppId(appIdInput.getText().toString());
                        config.setRestKey(restKeyInput.getText().toString());
                        config.setHost(hostInput.getText().toString());
                        config.setTable(tableInput.getText().toString());
                        if(!config.isConfigured()){
                            toast(R.string.toast_cloud_missing);
                            return;
                        }
                        toast(R.string.toast_cloud_saved);
                        testCloud(new CloudConfig(ProfileActivity.this));
                    }
                })
                .setNeutralButton(R.string.btn_cloud_defaults,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        CloudConfig fresh=new CloudConfig(ProfileActivity.this);
                        fresh.resetToDefaults();
                        toast(R.string.toast_cloud_reset);
                        testCloud(new CloudConfig(ProfileActivity.this));
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private EditText addField(LinearLayout parent,String label,String value,int padding) {
        TextView title=new TextView(this);
        title.setText(label);
        title.setTextSize(13);
        title.setPadding(0,padding,0,0);
        parent.addView(title,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText input=new EditText(this);
        input.setSingleLine(true);
        input.setText(value);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(padding,padding,padding,padding);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin=padding/3;
        parent.addView(input,params);
        return input;
    }

    private void testCloud(final CloudConfig config) {
        final Repository repository=Repository.get(this);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                boolean success;
                String detail;
                try{
                    CloudApi.VerifyResult result=CloudApi.verify(config);
                    int users=CloudApi.uploadPendingUsers(config,repository);
                    int uploaded=CloudApi.uploadPending(config,repository);
                    success=true;
                    detail=result.host+"\n"+result.table;
                    if(users>0){
                        detail=detail+"\n"+getString(R.string.cloud_synced_users,users);
                    }
                    if(uploaded>0){
                        detail=detail+"\n"+getString(R.string.cloud_synced_count,uploaded);
                    }
                }catch(Exception e){
                    success=false;
                    detail=e.getMessage()==null?getString(R.string.toast_cloud_fail):e.getMessage();
                }
                final boolean ok=success;
                final String message=detail;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        new AlertDialog.Builder(ProfileActivity.this)
                                .setTitle(ok?R.string.toast_cloud_ok:R.string.toast_cloud_fail)
                                .setMessage(message)
                                .setPositiveButton(R.string.btn_confirm,null)
                                .show();
                    }
                });
            }
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_logout)
                .setMessage(R.string.dialog_logout_msg)
                .setPositiveButton(R.string.btn_confirm,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        session.clear();
                        toast(R.string.toast_logged_out);
                        restartToLogin();
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }
}
