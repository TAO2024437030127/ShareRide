package com.example.shareride;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.adapter.RideAdapter;
import com.example.shareride.model.Ride;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.CampusCatalog;
import com.example.shareride.util.Validator;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class RideListActivity extends BaseActivity {
    public static final String EXTRA_OWNER_MODE="owner_mode";

    private final ActivityResultLauncher<Intent> destinationLauncher=registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),new ActivityResultCallback<ActivityResult>() {
        @Override
        public void onActivityResult(ActivityResult result) {
            if(result.getResultCode()!=RESULT_OK||result.getData()==null){
                return;
            }
            String value=result.getData().getStringExtra(DestinationActivity.EXTRA_DESTINATION);
            if(Validator.isBlank(value)){
                return;
            }
            filterToPlace=value.trim();
            showToValue();
        }
    });

    private RideAdapter rideAdapter;
    private View emptyView;
    private TextView emptyText;
    private TextView countText;
    private TextView filterFromValue;
    private TextView filterToValue;
    private TextView filterDateValue;
    private CloudConfig cloudConfig;
    private String filterFromPlace="";
    private String filterToPlace="";
    private String filterDateText="";
    private boolean ownerMode;
    private boolean cloudMode;
    private boolean loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_list);
        ownerMode=getIntent().getBooleanExtra(EXTRA_OWNER_MODE,false);
        cloudConfig=new CloudConfig(this);
        filterFromValue=findViewById(R.id.filterFromValue);
        filterToValue=findViewById(R.id.filterToValue);
        filterDateValue=findViewById(R.id.filterDateValue);
        emptyView=findViewById(R.id.emptyView);
        emptyText=findViewById(R.id.emptyText);
        countText=findViewById(R.id.countText);
        View fromField=findViewById(R.id.filterFromField);
        View toField=findViewById(R.id.filterToField);
        View dateField=findViewById(R.id.filterDateField);
        Button filterButton=findViewById(R.id.filterButton);
        Button resetButton=findViewById(R.id.resetButton);
        rideAdapter=new RideAdapter(new RideAdapter.OnRideClickListener() {
            @Override
            public void onRideClick(Ride ride) {
                if(cloudMode){
                    showCloudDialog(ride);
                }else{
                    RideDetailActivity.start(RideListActivity.this,ride.id);
                }
            }
        });
        RecyclerView list=findViewById(R.id.rideList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(rideAdapter);
        if(ownerMode){
            bindHeader(R.string.header_my_ride);
            showBackButton();
            findViewById(R.id.filterCard).setVisibility(View.GONE);
            emptyText.setText(R.string.empty_my_ride);
            hideBottomNav();
        }else{
            bindHeader(R.string.header_ride_list);
            showBackButton();
            setupBottomNav(R.id.navRide);
        }
        fromField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCampusDialog();
            }
        });
        toField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                destinationLauncher.launch(new Intent(RideListActivity.this,DestinationActivity.class));
            }
        });
        dateField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDateDialog();
            }
        });
        filterButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                applyFilter();
            }
        });
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                resetFilter();
            }
        });
        showFromValue();
        showToValue();
        showDateValue();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cloudMode=!ownerMode&&cloudConfig.isConfigured();
        if(cloudMode){
            final String user=cloudUser();
            rideAdapter.enableJoin(new RideAdapter.OnJoinClickListener() {
                @Override
                public void onJoinClick(Ride ride) {
                    joinCloud(ride,user);
                }
            },new RideAdapter.OnDeleteClickListener() {
                @Override
                public void onDeleteClick(Ride ride) {
                    confirmDelete(ride);
                }
            },user);
        }
        reload();
    }

    private void showCampusDialog() {
        final List<String> options=new ArrayList<>();
        options.add(getString(R.string.option_any_campus));
        options.addAll(CampusCatalog.campuses());
        new AlertDialog.Builder(this)
                .setTitle(R.string.label_campus)
                .setItems(options.toArray(new String[0]),new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        if(which==0){
                            filterFromPlace="";
                            showFromValue();
                            return;
                        }
                        showGateDialog(options.get(which));
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private void showGateDialog(final String campus) {
        final List<String> gates=new ArrayList<>();
        gates.add(getString(R.string.option_any_gate));
        gates.addAll(CampusCatalog.gates(campus));
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_pick_gate)
                .setItems(gates.toArray(new String[0]),new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        if(which==0){
                            filterFromPlace=campus;
                        }else{
                            filterFromPlace=CampusCatalog.buildFromPlace(campus,gates.get(which));
                        }
                        showFromValue();
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private void showDateDialog() {
        Calendar calendar=Calendar.getInstance();
        if(!Validator.isBlank(filterDateText)){
            String[] parts=filterDateText.split("-");
            if(parts.length==3){
                try{
                    calendar.set(Integer.parseInt(parts[0]),Integer.parseInt(parts[1])-1,Integer.parseInt(parts[2]));
                }catch(Exception ignored){
                }
            }
        }
        DatePickerDialog dialog=new DatePickerDialog(this,new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker picker,int year,int month,int day) {
                filterDateText=String.format("%04d-%02d-%02d",year,month+1,day);
                showDateValue();
            }
        },calendar.get(Calendar.YEAR),calendar.get(Calendar.MONTH),calendar.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void showFromValue() {
        if(Validator.isBlank(filterFromPlace)){
            filterFromValue.setText(R.string.hint_any_gate);
            filterFromValue.setTextColor(getColor(R.color.text_hint));
        }else{
            filterFromValue.setText(filterFromPlace);
            filterFromValue.setTextColor(getColor(R.color.text_primary));
        }
    }

    private void showToValue() {
        if(Validator.isBlank(filterToPlace)){
            filterToValue.setText(R.string.hint_select_destination);
            filterToValue.setTextColor(getColor(R.color.text_hint));
        }else{
            filterToValue.setText(filterToPlace);
            filterToValue.setTextColor(getColor(R.color.text_primary));
        }
    }

    private void showDateValue() {
        if(Validator.isBlank(filterDateText)){
            filterDateValue.setText(R.string.hint_any_date);
            filterDateValue.setTextColor(getColor(R.color.text_hint));
        }else{
            filterDateValue.setText(filterDateText);
            filterDateValue.setTextColor(getColor(R.color.text_primary));
        }
    }

    private void applyFilter() {
        if(Validator.isBlank(filterFromPlace)&&Validator.isBlank(filterToPlace)&&Validator.isBlank(filterDateText)){
            toast(R.string.toast_no_condition);
            return;
        }
        reload();
    }

    private void resetFilter() {
        filterFromPlace="";
        filterToPlace="";
        filterDateText="";
        showFromValue();
        showToValue();
        showDateValue();
        toast(R.string.toast_filter_reset);
        reload();
    }

    private void reload() {
        if(ownerMode){
            List<Ride> rides=repository.queryRidesByOwner(session.getUserId());
            rideAdapter.setData(rides);
            emptyView.setVisibility(rides.isEmpty()?View.VISIBLE:View.GONE);
            countText.setText(getString(R.string.rides_count,rides.size()));
            return;
        }
        if(cloudMode){
            loadCloud();
            return;
        }
        List<Ride> rides=repository.queryAvailableRides(filterFromPlace,filterToPlace,filterDateText);
        rideAdapter.setData(rides);
        emptyView.setVisibility(rides.isEmpty()?View.VISIBLE:View.GONE);
        countText.setText(getString(R.string.rides_count_offline,rides.size()));
    }

    private void loadCloud() {
        if(loading){
            return;
        }
        loading=true;
        countText.setText(R.string.live_loading);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    final List<Ride> rides=filterCloud(CloudApi.fetchRides(cloudConfig));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading=false;
                            rideAdapter.setData(rides);
                            emptyView.setVisibility(rides.isEmpty()?View.VISIBLE:View.GONE);
                            countText.setText(getString(R.string.rides_count_cloud,rides.size()));
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading=false;
                            List<Ride> rides=repository.queryAvailableRides(filterFromPlace,filterToPlace,filterDateText);
                            rideAdapter.setData(rides);
                            emptyView.setVisibility(rides.isEmpty()?View.VISIBLE:View.GONE);
                            countText.setText(getString(R.string.rides_count_offline,rides.size()));
                        }
                    });
                }
            }
        });
    }

    private List<Ride> filterCloud(List<Ride> source) {
        List<Ride> result=new ArrayList<>();
        for(Ride ride:source){
            if(!Validator.isBlank(filterFromPlace)&&!ride.fromPlace.contains(filterFromPlace)){
                continue;
            }
            if(!Validator.isBlank(filterToPlace)&&!ride.toPlace.contains(filterToPlace)){
                continue;
            }
            if(!Validator.isBlank(filterDateText)&&!filterDateText.equals(ride.departDate)){
                continue;
            }
            result.add(ride);
        }
        return result;
    }

    private void showCloudDialog(final Ride ride) {
        final String user=cloudUser();
        final boolean mine=isMine(ride,user);
        final boolean joined=ride.remoteMembers.contains(user);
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
                    leaveCloud(ride,user);
                }
            });
        }else if(ride.memberCount<ride.seats){
            builder.setPositiveButton(R.string.btn_join,new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog,int which) {
                    joinCloud(ride,user);
                }
            });
        }
        builder.show();
    }

    private void joinCloud(final Ride ride,final String user) {
        if(Validator.isBlank(user)){
            return;
        }
        countText.setText(R.string.online_status_joining);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.joinRide(cloudConfig,ride.remoteId,user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_online_join_ok);
                            loadCloud();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_join_failed):detail);
                            loadCloud();
                        }
                    });
                }
            }
        });
    }

    private void leaveCloud(final Ride ride,final String user) {
        countText.setText(R.string.online_status_leaving);
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    CloudApi.leaveRide(cloudConfig,ride.remoteId,user);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast(R.string.toast_leave_ok);
                            loadCloud();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_join_failed):detail);
                            loadCloud();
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
                        deleteCloud(ride);
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private void deleteCloud(final Ride ride) {
        final String user=cloudUser();
        if(Validator.isBlank(user)){
            return;
        }
        countText.setText(R.string.live_loading);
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
                            loadCloud();
                        }
                    });
                }catch(final Exception e){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String detail=e.getMessage();
                            toast(Validator.isBlank(detail)?getString(R.string.toast_delete_failed):detail);
                            loadCloud();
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

    public static void startOwnerMode(BaseActivity activity) {
        Intent intent=new Intent(activity,RideListActivity.class);
        intent.putExtra(EXTRA_OWNER_MODE,true);
        activity.startActivity(intent);
    }
}
