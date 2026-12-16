package com.example.shareride;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.adapter.RideAdapter;
import com.example.shareride.db.Repository;
import com.example.shareride.model.Ride;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.Validator;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends BaseActivity {
    private RideAdapter liveAdapter;
    private TextView liveCount;
    private TextView liveStatus;
    private boolean liveLoading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        bindHeader(R.string.header_home);
        setHeaderSubtitle(R.string.header_home_subtitle);
        liveCount=findViewById(R.id.liveCount);
        liveStatus=findViewById(R.id.liveStatus);
        liveAdapter=new RideAdapter(new RideAdapter.OnRideClickListener() {
            @Override
            public void onRideClick(Ride ride) {
                goTo(OnlineRidesActivity.class);
            }
        });
        RecyclerView liveList=findViewById(R.id.liveList);
        liveList.setLayoutManager(new LinearLayoutManager(this));
        liveList.setAdapter(liveAdapter);
        findViewById(R.id.entryRideList).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(RideListActivity.class);
            }
        });
        findViewById(R.id.entryPublish).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(PublishRideActivity.class);
            }
        });
        findViewById(R.id.entryRequest).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                RideListActivity.startOwnerMode(HomeActivity.this);
            }
        });
        findViewById(R.id.entryRecord).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(RecordListActivity.class);
            }
        });
        findViewById(R.id.liveViewAll).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goTo(OnlineRidesActivity.class);
            }
        });
        setupBottomNav(R.id.navHome);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(!session.isLogin()){
            restartToLogin();
            return;
        }
        refresh();
    }

    private void refresh() {
        if(!requireCurrentUser()){
            return;
        }
        String name=Validator.isBlank(currentUser.name)?getString(R.string.student_default_name):currentUser.name;
        TextView greeting=findViewById(R.id.greetingText);
        greeting.setText(getString(R.string.greeting,name));
        loadLive();
    }

    private void loadLive() {
        final CloudConfig config=new CloudConfig(this);
        final String user=cloudUser();
        liveAdapter.enableJoin(new RideAdapter.OnJoinClickListener() {
            @Override
            public void onJoinClick(Ride ride) {
                joinLive(config,ride,user);
            }
        },new RideAdapter.OnDeleteClickListener() {
            @Override
            public void onDeleteClick(Ride ride) {
                confirmDelete(config,ride,user);
            }
        },user);
        if(liveLoading){
            return;
        }
        if(!config.isConfigured()){
            liveAdapter.setData(new ArrayList<Ride>());
            liveCount.setText("");
            liveStatus.setVisibility(View.VISIBLE);
            liveStatus.setText(R.string.live_offline);
            return;
        }
        liveLoading=true;
        liveCount.setText("");
        liveStatus.setVisibility(View.VISIBLE);
        liveStatus.setText(R.string.live_loading);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    try{
                        Repository local=Repository.get(HomeActivity.this);
                        CloudApi.uploadPendingUsers(config,local);
                        CloudApi.uploadPending(config,local);
                    }catch(Exception ignored){
                    }
                    final List<Ride> rides=CloudApi.fetchRides(config);
                    final List<Ride> top=new ArrayList<>();
                    for(int i=0;i<rides.size()&&i<5;i++){
                        top.add(rides.get(i));
                    }
                    final int total=rides.size();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            liveLoading=false;
                            liveAdapter.setData(top);
                            liveCount.setText(getString(R.string.live_count,total));
                            if(top.isEmpty()){
                                liveStatus.setVisibility(View.VISIBLE);
                                liveStatus.setText(R.string.live_empty);
                            }else{
                                liveStatus.setVisibility(View.GONE);
                            }
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            liveLoading=false;
                            liveAdapter.setData(new ArrayList<Ride>());
                            liveCount.setText("");
                            liveStatus.setVisibility(View.VISIBLE);
                            liveStatus.setText(R.string.live_error);
                        }
                    });
                }
            }
        });
    }

    private void joinLive(final CloudConfig config,final Ride ride,final String user) {
        if(Validator.isBlank(user)){
            return;
        }
        liveStatus.setVisibility(View.VISIBLE);
        liveStatus.setText(R.string.online_status_joining);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.joinRide(config,ride.remoteId,user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_online_join_ok);
                            loadLive();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_join_failed);
                            loadLive();
                        }
                    });
                }
            }
        });
    }

    private void confirmDelete(final CloudConfig config,final Ride ride,final String user) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_msg)
                .setPositiveButton(R.string.btn_delete,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        deleteLive(config,ride,user);
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private void deleteLive(final CloudConfig config,final Ride ride,final String user) {
        if(Validator.isBlank(user)){
            return;
        }
        liveStatus.setVisibility(View.VISIBLE);
        liveStatus.setText(R.string.online_status_deleting);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.deleteRide(config,ride.remoteId,user);
                    repository.deleteRideByRemoteId(ride.remoteId);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_delete_ok);
                            loadLive();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_delete_failed):detail);
                            loadLive();
                        }
                    });
                }
            }
        });
    }

    private String cloudUser() {
        if(currentUser==null){
            return "";
        }
        return Validator.isBlank(currentUser.username)?String.valueOf(currentUser.id):currentUser.username;
    }
}
