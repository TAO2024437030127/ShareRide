package com.example.shareride;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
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

public class OnlineRidesActivity extends BaseActivity {
    private RideAdapter adapter;
    private TextView serverText;
    private TextView statusText;
    private TextView emptyText;
    private CloudConfig cloudConfig;
    private boolean loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online_rides);
        bindHeader(R.string.header_online);
        showBackButton();
        cloudConfig=new CloudConfig(this);
        serverText=findViewById(R.id.serverText);
        statusText=findViewById(R.id.statusText);
        emptyText=findViewById(R.id.emptyText);
        Button refreshButton=findViewById(R.id.refreshButton);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                loadRides();
            }
        });
        adapter=new RideAdapter(new RideAdapter.OnRideClickListener() {
            @Override
            public void onRideClick(Ride ride) {
                showRideDialog(ride);
            }
        });
        RecyclerView list=findViewById(R.id.onlineList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        serverText.setText(getString(R.string.online_server,cloudConfig.getHost(),cloudConfig.getTable()));
        final String user=cloudUser();
        adapter.enableJoin(new RideAdapter.OnJoinClickListener() {
            @Override
            public void onJoinClick(Ride ride) {
                joinRide(ride,user);
            }
        },new RideAdapter.OnDeleteClickListener() {
            @Override
            public void onDeleteClick(Ride ride) {
                confirmDelete(ride);
            }
        },user);
        loadRides();
    }

    private void loadRides() {
        if(loading){
            return;
        }
        if(!cloudConfig.isConfigured()){
            adapter.setData(new ArrayList<Ride>());
            emptyText.setVisibility(View.VISIBLE);
            statusText.setText(R.string.online_status_unconfigured);
            return;
        }
        loading=true;
        statusText.setText(R.string.online_status_connecting);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    try{
                        CloudApi.uploadPending(cloudConfig,Repository.get(OnlineRidesActivity.this));
                    }catch(Exception ignored){
                    }
                    final List<Ride> rides=CloudApi.fetchRides(cloudConfig);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading=false;
                            adapter.setData(rides);
                            emptyText.setVisibility(rides.isEmpty()?View.VISIBLE:View.GONE);
                            statusText.setText(getString(R.string.online_status_ok,rides.size()));
                        }
                    });
                }catch(final Exception e){
                    android.util.Log.e("ShareRideCloud","fetch failed",e);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading=false;
                            adapter.setData(new ArrayList<Ride>());
                            emptyText.setVisibility(View.VISIBLE);
                            statusText.setText(R.string.online_status_fail);
                        }
                    });
                }
            }
        });
    }

    private void showRideDialog(final Ride ride) {
        final String user=cloudUser();
        final boolean joined=ride.remoteMembers.contains(user);
        final boolean mine=isMine(ride,user);
        StringBuilder message=new StringBuilder();
        message.append(getString(R.string.online_ride_info,ride.departDate,ride.departTime,ride.memberCount,ride.seats));
        if(!Validator.isBlank(ride.ownerName)){
            message.append("\n").append(getString(R.string.online_ride_owner,ride.ownerName));
        }
        if(mine){
            message.append("\n").append(getString(R.string.online_ride_yours));
        }else if(!joined&&ride.memberCount>=ride.seats){
            message.append("\n").append(getString(R.string.toast_join_full));
        }
        AlertDialog.Builder builder=new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.ride_route,ride.fromPlace,ride.toPlace));
        builder.setMessage(message.toString());
        builder.setNegativeButton(R.string.btn_cancel,null);
        if(mine){
            builder.setPositiveButton(R.string.btn_delete,new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog,int which) {
                    confirmDelete(ride);
                }
            });
            builder.show();
            return;
        }
        if(joined){
            builder.setPositiveButton(R.string.btn_leave,new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog,int which) {
                    leaveRide(ride,user);
                }
            });
        }else if(ride.memberCount<ride.seats){
            builder.setPositiveButton(R.string.btn_join,new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog,int which) {
                    joinRide(ride,user);
                }
            });
        }
        builder.show();
    }

    private void joinRide(final Ride ride,final String user) {
        statusText.setText(R.string.online_status_joining);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.joinRide(cloudConfig,ride.remoteId,user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_online_join_ok);
                            loadRides();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_join_failed):detail);
                            loadRides();
                        }
                    });
                }
            }
        });
    }

    private void leaveRide(final Ride ride,final String user) {
        statusText.setText(R.string.online_status_leaving);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.leaveRide(cloudConfig,ride.remoteId,user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_leave_ok);
                            loadRides();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_join_failed):detail);
                            loadRides();
                        }
                    });
                }
            }
        });
    }

    private void confirmDelete(final Ride ride) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_msg)
                .setPositiveButton(R.string.btn_delete,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        deleteRide(ride);
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private void deleteRide(final Ride ride) {
        final String user=cloudUser();
        if(Validator.isBlank(user)){
            return;
        }
        statusText.setText(R.string.online_status_deleting);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.deleteRide(cloudConfig,ride.remoteId,user);
                    repository.deleteRideByRemoteId(ride.remoteId);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_delete_ok);
                            loadRides();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_delete_failed):detail);
                            loadRides();
                        }
                    });
                }
            }
        });
    }

    private String cloudUser() {
        if(!requireCurrentUser()||currentUser==null){
            return "";
        }
        return Validator.isBlank(currentUser.username)?String.valueOf(currentUser.id):currentUser.username;
    }

    private boolean isMine(Ride ride,String user) {
        if(Validator.isBlank(user)){
            return false;
        }
        if(!Validator.isBlank(ride.ownerAccount)){
            return user.equalsIgnoreCase(ride.ownerAccount);
        }
        return user.equalsIgnoreCase(ride.ownerName);
    }
}
